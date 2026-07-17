package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "modality_sop_classes")
@Data
public class ModalitySopClass {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "modality_code", nullable = false, length = 10)
    private String modalityCode;

    @Column(name = "sop_class_uid", nullable = false, length = 100)
    private String sopClassUid;
}
