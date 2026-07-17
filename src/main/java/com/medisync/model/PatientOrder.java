package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "patient_orders")
@Data
public class PatientOrder {

    @Id
    @Column(length = 50)
    private String id; // Custom order identifier

    @Column(name = "patient_mrn", nullable = false, length = 50)
    private String patientMrn;

    @Column(name = "cpt_code", nullable = false, length = 20)
    private String cptCode;

    @Column(name = "machine_id", nullable = false, length = 50)
    private String machineId;

    @Column(nullable = false, length = 20)
    private String priority; // 'Routine', 'Urgent', 'STAT'

    @Column(name = "scheduled_date_time", nullable = false)
    private OffsetDateTime scheduledDateTime;

    @Column(nullable = false, unique = true, length = 50)
    private String accession;

    @Column(columnDefinition = "TEXT")
    private String indication;

    @Column(length = 20)
    private String status = "Scheduled"; // 'Scheduled', 'In Progress', 'Completed', 'Cancelled'

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
