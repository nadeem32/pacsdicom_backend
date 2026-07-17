package com.medisync.controller;

import com.medisync.model.Machine;
import com.medisync.model.PatientOrder;
import com.medisync.model.Patient;
import com.medisync.repository.MachineRepository;
import com.medisync.service.DicomListenerService;
import com.medisync.service.WorklistFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/validator")
@CrossOrigin(origins = "*")
public class DicomValidatorController {

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private DicomListenerService dicomListenerService;

    @Autowired
    private WorklistFileService worklistFileService;

    @PostMapping("/generate-test-xml")
    public ResponseEntity<?> generateAndValidateXml(@RequestBody Map<String, String> payload) {
        String machineId = payload.get("machineId");
        String patientName = payload.get("patientName");
        String patientId = payload.get("patientId");
        String accession = payload.get("accession");
        String modality = payload.get("modality");

        if (machineId == null || machineId.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Machine ID is required.");
        }

        Optional<Machine> machOpt = machineRepository.findById(machineId);
        if (machOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Machine not found.");
        }

        Machine machine = machOpt.get();
        if (machine.getWorklistFolder() == null || machine.getWorklistFolder().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Select machine has no configured Worklist Folder Path.");
        }

        // 1. Mock Patient and PatientOrder
        Patient patient = new Patient();
        patient.setMrn(patientId != null ? patientId : "TEST-MRN-999");
        patient.setName(patientName != null ? patientName : "TEST^PATIENT");
        patient.setDob(LocalDate.of(1985, 5, 20));
        patient.setGender("Male");

        PatientOrder order = new PatientOrder();
        order.setAccession(accession != null ? accession : "TEST-ACCESSION");
        order.setPatientMrn(patient.getMrn());
        order.setCptCode("70551");
        order.setMachineId(machine.getId());
        order.setScheduledDateTime(OffsetDateTime.now());

        // 2. Generate XML Worklist
        worklistFileService.generateWorklistFileForTest(machine, order, patient);

        // 3. Read generated file and perform validation checks
        File folder = new File(machine.getWorklistFolder(), machine.getId());
        File xmlFile = new File(folder, order.getAccession() + ".xml");

        if (!xmlFile.exists()) {
            return ResponseEntity.internalServerError().body("Failed to write XML file to: " + xmlFile.getAbsolutePath());
        }

        String content;
        try {
            content = Files.readString(xmlFile.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Could not read generated XML file: " + e.getMessage());
        }

        // 4. Validate tags presence
        Map<String, Boolean> tags = new HashMap<>();
        tags.put("00080005 (Character Set)", content.contains("tag=\"00080005\""));
        tags.put("00080050 (Accession Number)", content.contains("tag=\"00080050\""));
        tags.put("00100010 (Patient Name)", content.contains("tag=\"00100010\""));
        tags.put("00100020 (Patient ID)", content.contains("tag=\"00100020\""));
        tags.put("00100030 (Patient Birthdate)", content.contains("tag=\"00100030\""));
        tags.put("00100040 (Patient Sex)", content.contains("tag=\"00100040\""));
        tags.put("0020000D (Study Instance UID)", content.contains("tag=\"0020000D\""));
        tags.put("00321060 (Requested Procedure)", content.contains("tag=\"00321060\""));
        tags.put("00400100 (Scheduled Step SQ)", content.contains("tag=\"00400100\""));
        tags.put("00080060 (Step Modality)", content.contains("tag=\"00080060\""));
        tags.put("00400001 (Scheduled Station AE)", content.contains("tag=\"00400001\""));
        tags.put("00400002 (Step Start Date)", content.contains("tag=\"00400002\""));

        boolean allValid = !tags.values().contains(false);

        Map<String, Object> result = new HashMap<>();
        result.put("filePath", xmlFile.getAbsolutePath());
        result.put("xmlContent", content);
        result.put("tagsVerified", tags);
        result.put("isValid", allValid);

        return ResponseEntity.ok(result);
    }

    @PostMapping("/simulate-cstore")
    public ResponseEntity<?> simulateCstorePush(@RequestBody Map<String, String> payload) {
        String machineId = payload.get("machineId");
        String accession = payload.get("accession");
        String patientName = payload.get("patientName");
        String patientId = payload.get("patientId");
        String modality = payload.get("modality");

        if (machineId == null || machineId.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Machine ID is required.");
        }

        Optional<Machine> machOpt = machineRepository.findById(machineId);
        if (machOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Machine not found.");
        }

        Machine machine = machOpt.get();
        String finalAccession = accession != null ? accession : "TEST-ACCESSION";
        String finalPatName = patientName != null ? patientName : "TEST^PATIENT";
        String finalPatId = patientId != null ? patientId : "TEST-MRN-999";
        String finalModality = modality != null ? modality : machine.getModality();

        // 1. Generate Mock DICOM bytes
        String testSopClassUid = "1.2.840.10008.5.1.4.1.1.2"; // Standard CT Image Storage SOP
        byte[] mockBytes = createMockDicomBytes(finalPatName, finalPatId, finalAccession, finalModality, testSopClassUid);

        // 2. Invoke DicomListenerService processing (Simulate IP from defined machine)
        String clientIp = machine.getIpAddress() != null && !machine.getIpAddress().trim().isEmpty() 
                ? machine.getIpAddress() 
                : "127.0.0.1";

        com.medisync.model.ImageArchiveManifest manifest = dicomListenerService.processIncomingDicom(mockBytes, "simulated_" + finalAccession + ".dcm", clientIp);

        if (manifest == null) {
            return ResponseEntity.internalServerError().body("C-STORE Push Simulation Rejected. Check if SOP Class " + testSopClassUid + " is linked/allowed for modality " + finalModality);
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "C-STORE Push Simulation Successful!",
                "manifestId", manifest.getId(),
                "fileSavedPath", manifest.getFilePath(),
                "fileSizeBytes", manifest.getFileSizeBytes()
        ));
    }

    private byte[] createMockDicomBytes(String patientName, String patientId, String accession, String modality, String sopClassUid) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            // 1. Preamble (128 bytes)
            baos.write(new byte[128]);
            
            // 2. DICOM Signature
            baos.write("DICM".getBytes(StandardCharsets.US_ASCII));
            
            // Helper to write standard explicit short tag: [Group/Element] [VR] [Length] [Value]
            writeDicomTag(baos, (byte) 0x08, (byte) 0x00, (byte) 0x50, (byte) 0x00, "SH", accession);
            writeDicomTag(baos, (byte) 0x08, (byte) 0x00, (byte) 0x0D, (byte) 0x00, "UI", "1.2.826.0.1.3680043.8.1963.999." + System.currentTimeMillis());
            writeDicomTag(baos, (byte) 0x10, (byte) 0x00, (byte) 0x10, (byte) 0x00, "PN", patientName);
            writeDicomTag(baos, (byte) 0x10, (byte) 0x00, (byte) 0x20, (byte) 0x00, "LO", patientId);
            writeDicomTag(baos, (byte) 0x08, (byte) 0x00, (byte) 0x16, (byte) 0x00, "UI", sopClassUid);
            writeDicomTag(baos, (byte) 0x08, (byte) 0x00, (byte) 0x60, (byte) 0x00, "CS", modality);
            
        } catch (IOException e) {
            e.printStackTrace();
        }
        return baos.toByteArray();
    }

    private void writeDicomTag(ByteArrayOutputStream baos, byte g1, byte g2, byte e1, byte e2, String vr, String value) throws IOException {
        if (value == null) value = "";
        byte[] valBytes = value.getBytes(StandardCharsets.UTF_8);
        baos.write(new byte[]{g1, g2, e1, e2});
        baos.write(vr.getBytes(StandardCharsets.US_ASCII));
        int len = valBytes.length;
        baos.write((byte) (len & 0xFF));
        baos.write((byte) ((len >> 8) & 0xFF));
        baos.write(valBytes);
    }
}
