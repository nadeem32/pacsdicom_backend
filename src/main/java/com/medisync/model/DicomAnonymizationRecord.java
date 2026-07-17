package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dicom_anonymization_records")
@Data
public class DicomAnonymizationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "original_accession", length = 50, nullable = false)
    private String originalAccession;

    @Column(name = "anonymized_accession", length = 50, nullable = false)
    private String anonymizedAccession;

    @Column(name = "original_patient_id", length = 50)
    private String originalPatientId;

    @Column(name = "anonymized_patient_id", length = 50)
    private String anonymizedPatientId;

    @Column(name = "original_patient_name", length = 150)
    private String originalPatientName;

    @Column(name = "anonymized_patient_name", length = 150)
    private String anonymizedPatientName;

    @Column(name = "disease_keyword", length = 100)
    private String diseaseKeyword;

    @Column(name = "original_file_path", length = 512)
    private String originalFilePath;

    @Column(name = "anonymized_file_path", length = 512)
    private String anonymizedFilePath;

    @Column(name = "anonymized_at")
    private OffsetDateTime anonymizedAt = OffsetDateTime.now();
}
