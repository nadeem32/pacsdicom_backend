package com.medisync.service;

import com.medisync.model.DicomArchiveManifest;
import com.medisync.model.DicomRoutingRule;
import com.medisync.repository.DicomArchiveManifestRepository;
import com.medisync.repository.DicomRoutingRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class DicomArchiveService {

    @Autowired
    private DicomRoutingRuleRepository routingRuleRepository;

    @Autowired
    private DicomArchiveManifestRepository archiveManifestRepository;

    /**
     * Move images from the second server's folder to the archive folder.
     */
    @Transactional
    public void archiveFilesForAccession(String accession, String modality) {
        if (accession == null || accession.trim().isEmpty()) {
            return;
        }

        // Find active routing rules matching modality
        List<DicomRoutingRule> rules = routingRuleRepository.findAll().stream()
                .filter(r -> r.getIsActive() != false && (modality == null || r.getModality() == null || modality.equalsIgnoreCase(r.getModality())))
                .toList();

        for (DicomRoutingRule rule : rules) {
            String destFolderPath = rule.getDestinationFolderPath();
            String archiveFolderPath = rule.getArchiveFolderPath();

            if (destFolderPath != null && !destFolderPath.trim().isEmpty() &&
                archiveFolderPath != null && !archiveFolderPath.trim().isEmpty()) {

                File s2AccessionDir = new File(destFolderPath, accession);
                File archiveAccessionDir = new File(archiveFolderPath, accession);

                if (s2AccessionDir.exists() && s2AccessionDir.isDirectory()) {
                    if (!archiveAccessionDir.exists()) {
                        archiveAccessionDir.mkdirs();
                    }

                    File[] files = s2AccessionDir.listFiles();
                    if (files != null) {
                        for (File file : files) {
                            if (file.isFile()) {
                                Path src = file.toPath();
                                Path dest = Paths.get(archiveAccessionDir.getAbsolutePath(), file.getName());

                                try {
                                    Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
                                    System.out.println("DICOM Archiver: Moved file to archive path: " + dest.toAbsolutePath());

                                    // Save log to DB
                                    DicomArchiveManifest manifest = new DicomArchiveManifest();
                                    manifest.setAccession(accession);
                                    manifest.setFileName(file.getName());
                                    manifest.setOriginalPath(src.toAbsolutePath().toString());
                                    manifest.setArchivePath(dest.toAbsolutePath().toString());
                                    manifest.setFileSizeBytes(file.length());
                                    manifest.setStatus("Archived");
                                    manifest.setArchivedAt(OffsetDateTime.now());
                                    archiveManifestRepository.save(manifest);

                                } catch (IOException e) {
                                    System.err.println("DICOM Archiver Error moving file " + file.getName() + ": " + e.getMessage());
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Revert files from the archive folder to the second server's folder.
     */
    @Transactional
    public void revertFilesForAccession(String accession) {
        List<DicomArchiveManifest> manifests = archiveManifestRepository.findByAccession(accession);
        for (DicomArchiveManifest manifest : manifests) {
            if ("Archived".equalsIgnoreCase(manifest.getStatus())) {
                File archiveFile = new File(manifest.getArchivePath());
                if (archiveFile.exists() && archiveFile.isFile()) {
                    File originalFile = new File(manifest.getOriginalPath());
                    File parentDir = originalFile.getParentFile();
                    if (!parentDir.exists()) {
                        parentDir.mkdirs();
                    }

                    try {
                        Files.move(archiveFile.toPath(), originalFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        manifest.setStatus("Restored");
                        manifest.setRestoredAt(OffsetDateTime.now());
                        archiveManifestRepository.save(manifest);
                        System.out.println("DICOM Archiver: Reverted file to original path: " + originalFile.getAbsolutePath());
                    } catch (IOException e) {
                        System.err.println("DICOM Archiver Error reverting file " + manifest.getFileName() + ": " + e.getMessage());
                    }
                }
            }
        }
    }

    /**
     * Re-archive files back to the archive folder.
     */
    @Transactional
    public void archiveAgainFilesForAccession(String accession) {
        List<DicomArchiveManifest> manifests = archiveManifestRepository.findByAccession(accession);
        for (DicomArchiveManifest manifest : manifests) {
            if ("Restored".equalsIgnoreCase(manifest.getStatus())) {
                File originalFile = new File(manifest.getOriginalPath());
                if (originalFile.exists() && originalFile.isFile()) {
                    File archiveFile = new File(manifest.getArchivePath());
                    File parentDir = archiveFile.getParentFile();
                    if (!parentDir.exists()) {
                        parentDir.mkdirs();
                    }

                    try {
                        Files.move(originalFile.toPath(), archiveFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        manifest.setStatus("Archived");
                        manifest.setArchivedAt(OffsetDateTime.now());
                        archiveManifestRepository.save(manifest);
                        System.out.println("DICOM Archiver: Re-archived file: " + archiveFile.getAbsolutePath());
                    } catch (IOException e) {
                        System.err.println("DICOM Archiver Error re-archiving file " + manifest.getFileName() + ": " + e.getMessage());
                    }
                }
            }
        }
    }
}
