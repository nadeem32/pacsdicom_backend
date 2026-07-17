package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "image_archive_manifest")
@Data
public class ImageArchiveManifest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "study_instance_uid", nullable = false, length = 120)
    private String studyInstanceUid;

    @Column(length = 50)
    private String accession; // Maps to studies.accession

    @Column(name = "file_path", nullable = false, columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "storage_tier", length = 20)
    private String storageTier = "Hot"; // 'Hot', 'Cool', 'Cold'

    @Column(length = 64)
    private String checksum;

    @Column(name = "is_encrypted")
    private Boolean isEncrypted = false;

    @Column(name = "retention_until")
    private LocalDate retentionUntil;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
