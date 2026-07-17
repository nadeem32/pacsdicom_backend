package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "modalities")
@Data
public class Modality {

    @Id
    @Column(length = 10)
    private String code; // Primary Key, e.g., 'CT', 'MRI'

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 100)
    private String category;

    @Column(length = 100)
    private String department = "Radiology";

    @Column(name = "ae_title", nullable = true, length = 50)
    private String aeTitle;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 20)
    private String status = "Active"; // 'Active', 'Inactive'

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
