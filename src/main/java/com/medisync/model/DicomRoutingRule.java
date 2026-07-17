package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dicom_routing_rules")
@Data
public class DicomRoutingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName;

    @Column(length = 10)
    private String modality; // Code referencing modalities.code

    @Column(name = "source_aet", length = 50)
    private String sourceAet;

    @Column(name = "destination_name", length = 100)
    private String destinationName;

    @Column(name = "destination_aet", length = 50)
    private String destinationAet;

    @Column(name = "destination_ip", length = 45)
    private String destinationIp;

    @Column(name = "destination_port")
    private Integer destinationPort;

    @Column(name = "destination_folder_path", length = 255)
    private String destinationFolderPath;

    @Column(name = "archive_folder_path", length = 255)
    private String archiveFolderPath;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
