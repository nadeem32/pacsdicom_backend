package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dicom_routing_manifests")
@Data
public class DicomRoutingManifest {

    @Id
    @Column(length = 50)
    private String accession; // Session / Accession Number

    @Column(length = 10)
    private String modality;

    @Column(name = "total_images_received")
    private Integer totalImagesReceived = 0;

    @Column(name = "total_images_done")
    private Integer totalImagesDone = 0;

    @Column(length = 20)
    private String status = "In Progress"; // "In Progress", "Completed", "Failed"

    @Column(name = "last_activity")
    private OffsetDateTime lastActivity = OffsetDateTime.now();
}
