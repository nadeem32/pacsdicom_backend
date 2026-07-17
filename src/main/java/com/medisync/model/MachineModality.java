package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "machine_modalities")
@Data
public class MachineModality {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "machine_id", nullable = false, length = 50)
    private String machineId;

    @Column(name = "modality_id", nullable = false, length = 50)
    private String modalityId;

    private Boolean selected = false;
}
