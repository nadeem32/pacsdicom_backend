package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "machine_tag_processing")
@Data
public class MachineTagProcessing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "machine_id", nullable = false, length = 50)
    private String machineId;

    @Column(name = "tag_name", length = 100)
    private String tagName;

    @Column(name = "tag_value", length = 100)
    private String tagValue;

    private Boolean selected = false;
}
