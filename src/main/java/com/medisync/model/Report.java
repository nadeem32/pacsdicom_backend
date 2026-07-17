package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "reports")
@Data
public class Report {

    @Id
    @Column(length = 50)
    private String id;

    @Column(nullable = false, unique = true, length = 50)
    private String accession;

    @Column(name = "patient_mrn", length = 50)
    private String patientMrn;

    @Column(length = 10)
    private String modality;

    @Column(name = "study_date")
    private LocalDate studyDate;

    @Column(length = 150)
    private String radiologist;

    @Column(name = "clinical_history", columnDefinition = "TEXT")
    private String clinicalHistory;

    @Column(columnDefinition = "TEXT")
    private String findings;

    @Column(columnDefinition = "TEXT")
    private String impression;

    @Column(length = 20)
    private String status = "Draft"; // 'Draft', 'Final', 'Signed'

    @Column(name = "signed_at")
    private OffsetDateTime signedAt;

    @Column(name = "signed_by", length = 150)
    private String signedBy;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
