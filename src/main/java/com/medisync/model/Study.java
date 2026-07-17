package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "studies")
@Data
public class Study {

    @Id
    @Column(length = 50)
    private String accession; // Primary key, maps to patient_orders.accession

    @Column(name = "patient_mrn", nullable = false, length = 50)
    private String patientMrn;

    @Column(length = 10)
    private String modality;

    @Column(name = "body_part", length = 100)
    private String bodyPart;

    @Column(length = 250)
    private String description;

    @Column(length = 20)
    private String status = "Scheduled"; // 'Scheduled', 'In Progress', 'Completed', 'Reported'

    @Column(name = "study_instance_uid", length = 120)
    private String studyInstanceUid;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "study_date")
    private LocalDate studyDate;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
