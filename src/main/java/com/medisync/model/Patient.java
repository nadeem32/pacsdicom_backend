package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "patients")
@Data
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String mrn;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 20)
    private String gender; // 'Male', 'Female', 'Other', 'Unknown'

    @Column(nullable = false)
    private LocalDate dob;

    @Column(length = 50)
    private String phone;

    @Column(length = 100)
    private String email;

    @Column(name = "sync_status", length = 20)
    private String syncStatus = "Local"; // 'Synced', 'Pending', 'Local', 'Failed'

    @Column(name = "emr_id", length = 50)
    private String emrId;

    @Column(name = "cnic_card", length = 50)
    private String cnicCard;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
