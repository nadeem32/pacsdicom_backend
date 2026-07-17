package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dicom_archive_manifests")
@Data
public class DicomArchiveManifest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50, nullable = false)
    private String accession;

    @Column(name = "study_instance_uid", length = 120)
    private String studyInstanceUid;

    @Column(name = "file_name", length = 255, nullable = false)
    private String fileName;

    @Column(name = "original_path", length = 512, nullable = false)
    private String originalPath;

    @Column(name = "archive_path", length = 512, nullable = false)
    private String archivePath;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(length = 20, nullable = false)
    private String status = "Archived"; // "Archived", "Restored"

    @Column(name = "archived_at")
    private OffsetDateTime archivedAt = OffsetDateTime.now();

    @Column(name = "restored_at")
    private OffsetDateTime restoredAt;
}
