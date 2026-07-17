package com.medisync.service;

import com.medisync.model.AuditLog;
import com.medisync.model.ImageArchiveManifest;
import com.medisync.model.Machine;
import com.medisync.model.Study;
import com.medisync.model.DicomRoutingManifest;
import com.medisync.model.DicomRoutingRule;
import com.medisync.repository.DicomRoutingManifestRepository;
import com.medisync.repository.DicomRoutingRuleRepository;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.ImageArchiveManifestRepository;
import com.medisync.repository.MachineRepository;
import com.medisync.repository.ModalitySopClassRepository;
import com.medisync.repository.StudyRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DicomListenerService {

    @Autowired
    private ImageArchiveManifestRepository manifestRepository;

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private ModalitySopClassRepository modalitySopClassRepository;

    @Autowired
    private DicomRoutingRuleRepository routingRuleRepository;

    @Autowired
    private DicomRoutingManifestRepository routingManifestRepository;

    private ServerSocket serverSocket;
    private boolean running = false;
    private final String archiveDir = "D:\\patient managment\\PatientManagment_Real_Project\\archive";
    private final int port = 11112;
    private final String aeTitle = "MEDISYNC_PACS";

    @PostConstruct
    public void startListener() {
        // Ensure archive directory exists
        try {
            Files.createDirectories(Paths.get(archiveDir));
        } catch (IOException e) {
            System.err.println("Could not create archive directory: " + e.getMessage());
        }

        // Start background TCP Server
        running = true;
        new Thread(this::listen).start();
    }

    private void listen() {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("DICOM listener started on Port: " + port + ", AE Title: " + aeTitle);
            
            while (running) {
                Socket socket = serverSocket.accept();
                new Thread(() -> handleConnection(socket)).start();
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("DICOM Server socket exception: " + e.getMessage());
            }
        }
    }

    private void handleConnection(Socket socket) {
        try (
            InputStream is = socket.getInputStream();
            BufferedInputStream bis = new BufferedInputStream(is)
        ) {
            System.out.println("Connected from modality client: " + socket.getRemoteSocketAddress());
            
            // Read incoming bytes
            byte[] buffer = new byte[8192];
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            int bytesRead;
            while ((bytesRead = bis.read(buffer)) != -1) {
                baos.write(buffer, 0, bytesRead);
                // Simple cap to prevent out-of-memory in testing
                if (baos.size() > 10 * 1024 * 1024) break; 
            }

            byte[] dicomData = baos.toByteArray();
            if (dicomData.length > 0) {
                // Process the DICOM C-STORE packet
                processIncomingDicom(dicomData, "tcp_upload_" + System.currentTimeMillis() + ".dcm", socket.getInetAddress().getHostAddress());
            }
        } catch (IOException e) {
            System.err.println("Error handling DICOM connection: " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    // Double-purpose DICOM parser (handles both TCP uploads and HTTP uploads)
    public ImageArchiveManifest processIncomingDicom(byte[] bytes, String fileName, String clientIp) {
        // 1. Parse DICOM headers (including SOP Class UID and Modality)
        DicomTags tags = parseDicomTags(bytes);

        // 2. Resolve sender Machine by client IP
        List<Machine> machines = machineRepository.findAll();
        Machine senderMachine = machines.stream()
                .filter(m -> clientIp.equals(m.getIpAddress()))
                .findFirst()
                .orElse(null);

        // Enforce SOP Class target policy if modality can be resolved
        String modalityCode = (senderMachine != null) ? senderMachine.getModality() : tags.modality;
        String sopClassUid = tags.sopClassUid;
        if (modalityCode != null && sopClassUid != null && !sopClassUid.trim().isEmpty()) {
            boolean isAllowed = modalitySopClassRepository.existsByModalityCodeAndSopClassUid(modalityCode, sopClassUid);
            if (!isAllowed) {
                // Reject transfer
                System.err.println("Rejected incoming DICOM file: SOP Class " + sopClassUid + " is not allowed for modality " + modalityCode + " (Sender IP: " + clientIp + ")");
                
                // Log security warning in Audit Logs
                AuditLog audit = new AuditLog();
                audit.setCategory("SECURITY");
                audit.setOperator("PACS_DAEMON");
                audit.setRole("System");
                audit.setDescription("DICOM C-STORE SCP: Rejected slice transfer. SOP Class UID " + sopClassUid + " is not registered/allowed for Modality " + modalityCode + ".");
                audit.setTarget(tags.accession != null ? tags.accession : "UNKNOWN");
                audit.setIpAddress(clientIp);
                audit.setSeverity("WARNING");
                audit.setTimestamp(OffsetDateTime.now());
                auditLogRepository.save(audit);
                
                return null;
            }
        }

        // 3. Resolve study association
        Study associatedStudy = null;
        if (tags.accession != null && !tags.accession.isEmpty()) {
            associatedStudy = studyRepository.findByAccession(tags.accession).orElse(null);
        }
        if (associatedStudy == null && tags.studyInstanceUid != null && !tags.studyInstanceUid.isEmpty()) {
            associatedStudy = studyRepository.findAll().stream()
                    .filter(s -> tags.studyInstanceUid.equals(s.getStudyInstanceUid()))
                    .findFirst()
                    .orElse(null);
        }

        // Fallbacks
        String finalAccession = (associatedStudy != null) ? associatedStudy.getAccession() : tags.accession;
        String finalStudyUid = (associatedStudy != null) ? associatedStudy.getStudyInstanceUid() : (tags.studyInstanceUid != null ? tags.studyInstanceUid : "1.2.826.0.1.3680043.8.1963.999");

        // 4. Resolve machine-wise output folder
        String baseDir = archiveDir;
        String machineId = "UNRESOLVED_MACHINE";
        if (senderMachine != null) {
            machineId = senderMachine.getId();
            if (senderMachine.getReceivedImagesFolder() != null && !senderMachine.getReceivedImagesFolder().trim().isEmpty()) {
                baseDir = senderMachine.getReceivedImagesFolder();
            }
        }

        File machineFolder = new File(baseDir, machineId);
        if (!machineFolder.exists()) {
            machineFolder.mkdirs();
        }

        Path filePath = Paths.get(machineFolder.getAbsolutePath(), finalStudyUid + "_" + UUID.randomUUID().toString().substring(0, 6) + ".dcm");
        try {
            Files.write(filePath, bytes);
        } catch (IOException e) {
            System.err.println("Failed to write DICOM file to disk: " + e.getMessage());
            return null;
        }

        // 5. Log to database
        ImageArchiveManifest manifest = new ImageArchiveManifest();
        manifest.setStudyInstanceUid(finalStudyUid);
        manifest.setAccession(finalAccession);
        manifest.setFilePath(filePath.toAbsolutePath().toString());
        manifest.setFileSizeBytes((long) bytes.length);
        manifest.setStorageTier("Hot");
        manifest.setChecksum(UUID.randomUUID().toString().replace("-", ""));
        manifest.setIsEncrypted(false);
        manifest.setRetentionUntil(LocalDate.now().plusYears(7));
        manifest = manifestRepository.save(manifest);

        // 6. Update study status to 'Completed'
        if (associatedStudy != null) {
            associatedStudy.setStatus("Completed");
            associatedStudy.setStudyDate(LocalDate.now());
            studyRepository.save(associatedStudy);
        }

        // 7. Audit Log C-STORE
        AuditLog audit = new AuditLog();
        audit.setCategory("CLINICAL");
        audit.setOperator("PACS_DAEMON");
        audit.setRole("Technician");
        audit.setDescription("DICOM C-STORE SCP: Received and stored slice file. SOP Class: " + tags.sopClassUid + ", Size: " + bytes.length + " bytes. Path: " + filePath.toAbsolutePath());
        audit.setTarget(finalAccession);
        audit.setIpAddress(clientIp);
        audit.setSeverity("INFO");
        audit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(audit);

        // 8. Automatic Local/Network Folder-Based DICOM Routing
        if (finalAccession != null && !finalAccession.trim().isEmpty()) {
            try {
                // Find all active routing rules matching the incoming image's modality
                List<DicomRoutingRule> activeRules = routingRuleRepository.findAll().stream()
                    .filter(r -> r.getIsActive() != false && modalityCode != null && modalityCode.equalsIgnoreCase(r.getModality()))
                    .collect(java.util.stream.Collectors.toList());

                if (!activeRules.isEmpty()) {
                    boolean routedAny = false;
                    for (DicomRoutingRule rule : activeRules) {
                        String destFolderPath = rule.getDestinationFolderPath();
                        if (destFolderPath != null && !destFolderPath.trim().isEmpty()) {
                            // Create accession folder inside the destination folder path
                            File destAccessionDir = new File(destFolderPath, finalAccession);
                            if (!destAccessionDir.exists()) {
                                destAccessionDir.mkdirs();
                            }
                            
                            // Define destination routed file path
                            String outFileName = "routed_" + UUID.randomUUID().toString().substring(0, 6) + "_" + filePath.getFileName().toString();
                            Path destFilePath = Paths.get(destAccessionDir.getAbsolutePath(), outFileName);
                            
                            // Copy the file
                            Files.copy(filePath, destFilePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                            routedAny = true;
                            System.out.println("DICOM Router: Copied slice to " + destFilePath.toAbsolutePath());
                        }
                    }

                    // 9. Update DicomRoutingManifest DB Entry
                    DicomRoutingManifest routingManifest = routingManifestRepository.findById(finalAccession)
                        .orElseGet(() -> {
                            DicomRoutingManifest rm = new DicomRoutingManifest();
                            rm.setAccession(finalAccession);
                            rm.setModality(modalityCode);
                            rm.setTotalImagesReceived(0);
                            rm.setTotalImagesDone(0);
                            return rm;
                        });

                    routingManifest.setTotalImagesReceived(routingManifest.getTotalImagesReceived() + 1);
                    if (routedAny) {
                        routingManifest.setTotalImagesDone(routingManifest.getTotalImagesDone() + 1);
                    }

                    if (routingManifest.getTotalImagesDone().equals(routingManifest.getTotalImagesReceived())) {
                        routingManifest.setStatus("Completed");
                    } else if (routingManifest.getTotalImagesDone() > 0) {
                        routingManifest.setStatus("Routing");
                    } else {
                        routingManifest.setStatus("Failed");
                    }
                    routingManifest.setLastActivity(OffsetDateTime.now());
                    routingManifestRepository.save(routingManifest);
                }
            } catch (Exception e) {
                System.err.println("DICOM Router Exception: " + e.getMessage());
            }
        }

        return manifest;
    }

    // Basic DICOM Header Tag Parser
    private DicomTags parseDicomTags(byte[] bytes) {
        DicomTags tags = new DicomTags();
        
        // DICOM preamble check: offset 128 has "DICM"
        if (bytes.length < 132) {
            return tags;
        }
        
        String sig = new String(bytes, 128, 4, StandardCharsets.US_ASCII);
        if (!"DICM".equals(sig)) {
            // Not a standard format; attempt raw scan or return empty
            return tags;
        }

        // Simple scan for common tags in binary array:
        tags.accession = searchTagValue(bytes, (byte) 0x08, (byte) 0x00, (byte) 0x50, (byte) 0x00);
        tags.studyInstanceUid = searchTagValue(bytes, (byte) 0x08, (byte) 0x00, (byte) 0x0D, (byte) 0x00);
        tags.patientName = searchTagValue(bytes, (byte) 0x10, (byte) 0x00, (byte) 0x10, (byte) 0x00);
        tags.patientId = searchTagValue(bytes, (byte) 0x10, (byte) 0x00, (byte) 0x20, (byte) 0x00);
        tags.sopClassUid = searchTagValue(bytes, (byte) 0x08, (byte) 0x00, (byte) 0x16, (byte) 0x00);
        tags.modality = searchTagValue(bytes, (byte) 0x08, (byte) 0x00, (byte) 0x60, (byte) 0x00);

        return tags;
    }

    private String searchTagValue(byte[] bytes, byte g1, byte g2, byte e1, byte e2) {
        for (int i = 132; i < bytes.length - 12; i++) {
            // Match group and element (DICOM tags are typically little endian)
            if (bytes[i] == g1 && bytes[i+1] == g2 && bytes[i+2] == e1 && bytes[i+3] == e2) {
                // Found tag index. Let's extract value.
                // Check if Explicit VR: next 2 bytes are letters (e.g. "UI", "SH", "PN", "LO")
                char c1 = (char) bytes[i+4];
                char c2 = (char) bytes[i+5];
                boolean explicit = Character.isUpperCase(c1) && Character.isUpperCase(c2);
                
                int lenOffset = explicit ? i + 6 : i + 4;
                int length = 0;
                int valOffset = 0;
                
                if (explicit) {
                    // Check VR types
                    if (c1 == 'O' || c1 == 'U' || c1 == 'S') { // OB, OW, UN, SQ, UT, UI etc.
                        // 4-byte length at offset +8 (explicit long)
                        if (c1 == 'U' && c2 == 'I') { // UI: Explicit short (2 bytes)
                            length = ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                            valOffset = i + 8;
                        } else {
                            length = ((bytes[i+9] & 0xFF) << 24) | ((bytes[i+8] & 0xFF) << 16) | ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                            valOffset = i + 10;
                        }
                    } else {
                        // 2-byte length at offset +6
                        length = ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                        valOffset = i + 8;
                    }
                } else {
                    // Implicit VR: 4-byte length at offset +4
                    length = ((bytes[i+7] & 0xFF) << 24) | ((bytes[i+6] & 0xFF) << 16) | ((bytes[i+5] & 0xFF) << 8) | (bytes[i+4] & 0xFF);
                    valOffset = i + 8;
                }

                if (length > 0 && length < 100 && valOffset + length <= bytes.length) {
                    String value = new String(bytes, valOffset, length, StandardCharsets.UTF_8).trim();
                    // Clean null terminator or trailing spaces
                    return value.replaceAll("[\\u0000\\s]+$", "");
                }
            }
        }
        return null;
    }

    private static class DicomTags {
        String accession;
        String studyInstanceUid;
        String patientName;
        String patientId;
        String sopClassUid;
        String modality;
    }

    @PreDestroy
    public void stopListener() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {}
        }
    }
}
