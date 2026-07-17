package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "dicom_sop_classes")
@Data
public class DicomSopClass {
    @Id
    @Column(length = 100)
    private String uid; // e.g., 1.2.840.10008.5.1.4.1.1.2 (CT Image Storage)

    @Column(nullable = false, length = 150)
    private String name; // e.g., CT Image Storage

    private Boolean active = true;
}
