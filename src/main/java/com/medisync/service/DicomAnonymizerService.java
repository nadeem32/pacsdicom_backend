package com.medisync.service;

import com.medisync.model.DicomAnonymizationRecord;
import com.medisync.model.DicomArchiveManifest;
import com.medisync.model.Report;
import com.medisync.repository.DicomAnonymizationRecordRepository;
import com.medisync.repository.DicomArchiveManifestRepository;
import com.medisync.repository.ReportRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class DicomAnonymizerService {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private DicomArchiveManifestRepository archiveManifestRepository;

    @Autowired
    private DicomAnonymizationRecordRepository anonymizationRecordRepository;

    private static final String DEFAULT_ANON_DIR = "d:/patient managment/PatientManagment_Real_Project/anonymized_research";

    /**
     * Search reports by disease keyword and return matching records.
     */
    public List<Report> searchReportsByDisease(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return reportRepository.findByFindingsContainingIgnoreCaseOrImpressionContainingIgnoreCaseOrClinicalHistoryContainingIgnoreCase(
                keyword, keyword, keyword
        );
    }

    /**
     * Anonymize DICOM files for a given report accession, write to anonymized folder, and save mappings.
     */
    @Transactional
    public List<DicomAnonymizationRecord> anonymizeAccession(String accession, String keyword, String destinationFolder) {
        String destDir = (destinationFolder == null || destinationFolder.trim().isEmpty()) ? DEFAULT_ANON_DIR : destinationFolder;
        File exportFolder = new File(destDir, accession);
        if (!exportFolder.exists()) {
            exportFolder.mkdirs();
        }

        List<DicomAnonymizationRecord> savedRecords = new ArrayList<>();
        List<DicomArchiveManifest> manifests = archiveManifestRepository.findByAccession(accession);

        if (manifests.isEmpty()) {
            System.err.println("DICOM Anonymizer: No file manifests found for accession " + accession);
            return savedRecords;
        }

        // Generate matching anonymized patient details
        String anonymizedName = "ANONYMOUS^PATIENT";
        String anonymizedPatientId = "ANON-ID-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String anonymizedAccession = "ANON-ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        for (DicomArchiveManifest manifest : manifests) {
            // Locate the physical file based on active archive status
            File fileToAnonymize = null;
            if ("Archived".equalsIgnoreCase(manifest.getStatus())) {
                fileToAnonymize = new File(manifest.getArchivePath());
            } else {
                fileToAnonymize = new File(manifest.getOriginalPath());
            }

            if (fileToAnonymize.exists() && fileToAnonymize.isFile()) {
                try {
                    byte[] fileBytes = Files.readAllBytes(fileToAnonymize.toPath());
                    
                    // Parse original patient name and id from header if possible
                    String originalName = searchTagValue(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x10, (byte) 0x00);
                    String originalPatientId = searchTagValue(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x20, (byte) 0x00);

                    // Perform in-place header updates
                    replaceTagValueInBytes(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x10, (byte) 0x00, anonymizedName);
                    replaceTagValueInBytes(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x20, (byte) 0x00, anonymizedPatientId);
                    replaceTagValueInBytes(fileBytes, (byte) 0x08, (byte) 0x00, (byte) 0x50, (byte) 0x00, anonymizedAccession);
                    replaceTagValueInBytes(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x30, (byte) 0x00, "19000101"); // Birth Date
                    replaceTagValueInBytes(fileBytes, (byte) 0x10, (byte) 0x00, (byte) 0x40, (byte) 0x00, "O");        // Patient Sex

                    // Save the anonymized file to research folder
                    File outAnonFile = new File(exportFolder, "anon_" + manifest.getFileName());
                    try (FileOutputStream fos = new FileOutputStream(outAnonFile)) {
                        fos.write(fileBytes);
                    }

                    // Save registry database record mapping real details to anonymized ones
                    DicomAnonymizationRecord record = new DicomAnonymizationRecord();
                    record.setOriginalAccession(accession);
                    record.setAnonymizedAccession(anonymizedAccession);
                    record.setOriginalPatientId(originalPatientId != null ? originalPatientId : "N/A");
                    record.setAnonymizedPatientId(anonymizedPatientId);
                    record.setOriginalPatientName(originalName != null ? originalName : "N/A");
                    record.setAnonymizedPatientName(anonymizedName);
                    record.setDiseaseKeyword(keyword);
                    record.setOriginalFilePath(fileToAnonymize.getAbsolutePath());
                    record.setAnonymizedFilePath(outAnonFile.getAbsolutePath());
                    record.setAnonymizedAt(OffsetDateTime.now());

                    anonymizationRecordRepository.save(record);
                    savedRecords.add(record);

                } catch (IOException e) {
                    System.err.println("DICOM Anonymizer: Failed to process file " + fileToAnonymize.getName() + ": " + e.getMessage());
                }
            }
        }

        return savedRecords;
    }

    private void replaceTagValueInBytes(byte[] bytes, byte g1, byte g2, byte e1, byte e2, String newValue) {
        int valOffset = findTagValueOffset(bytes, g1, g2, e1, e2);
        if (valOffset != -1) {
            int originalLength = getTagValueLength(bytes, g1, g2, e1, e2);
            if (originalLength > 0) {
                byte[] newBytes = newValue.getBytes(StandardCharsets.UTF_8);
                for (int j = 0; j < originalLength; j++) {
                    if (j < newBytes.length) {
                        bytes[valOffset + j] = newBytes[j];
                    } else {
                        bytes[valOffset + j] = 0x20; // Pad with whitespace
                    }
                }
            }
        }
    }

    private int findTagValueOffset(byte[] bytes, byte g1, byte g2, byte e1, byte e2) {
        for (int i = 132; i < bytes.length - 12; i++) {
            if (bytes[i] == g1 && bytes[i+1] == g2 && bytes[i+2] == e1 && bytes[i+3] == e2) {
                char c1 = (char) bytes[i+4];
                char c2 = (char) bytes[i+5];
                boolean explicit = Character.isUpperCase(c1) && Character.isUpperCase(c2);
                if (explicit) {
                    if (c1 == 'O' || c1 == 'U' || c1 == 'S') {
                        if (c1 == 'U' && c2 == 'I') {
                            return i + 8;
                        }
                        return i + 10;
                    }
                    return i + 8;
                } else {
                    return i + 8;
                }
            }
        }
        return -1;
    }

    private int getTagValueLength(byte[] bytes, byte g1, byte g2, byte e1, byte e2) {
        for (int i = 132; i < bytes.length - 12; i++) {
            if (bytes[i] == g1 && bytes[i+1] == g2 && bytes[i+2] == e1 && bytes[i+3] == e2) {
                char c1 = (char) bytes[i+4];
                char c2 = (char) bytes[i+5];
                boolean explicit = Character.isUpperCase(c1) && Character.isUpperCase(c2);
                if (explicit) {
                    if (c1 == 'O' || c1 == 'U' || c1 == 'S') {
                        if (c1 == 'U' && c2 == 'I') {
                            return ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                        }
                        return ((bytes[i+9] & 0xFF) << 24) | ((bytes[i+8] & 0xFF) << 16) | ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                    }
                    return ((bytes[i+7] & 0xFF) << 8) | (bytes[i+6] & 0xFF);
                } else {
                    return ((bytes[i+7] & 0xFF) << 24) | ((bytes[i+6] & 0xFF) << 16) | ((bytes[i+5] & 0xFF) << 8) | (bytes[i+4] & 0xFF);
                }
            }
        }
        return 0;
    }

    private String searchTagValue(byte[] bytes, byte g1, byte g2, byte e1, byte e2) {
        int valOffset = findTagValueOffset(bytes, g1, g2, e1, e2);
        int length = getTagValueLength(bytes, g1, g2, e1, e2);
        if (valOffset != -1 && length > 0 && valOffset + length <= bytes.length) {
            String value = new String(bytes, valOffset, length, StandardCharsets.UTF_8).trim();
            return value.replaceAll("[\\u0000\\s]+$", "");
        }
        return null;
    }
}
