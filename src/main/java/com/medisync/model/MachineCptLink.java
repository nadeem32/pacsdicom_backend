package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "machine_cpt_links", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"machine_id", "cpt_code"})
})
@Data
public class MachineCptLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "machine_id", nullable = false, length = 50)
    private String machineId; // References machines.id

    @Column(name = "cpt_code", nullable = false, length = 20)
    private String cptCode; // References test_setups.cpt

    @Column(nullable = false, length = 20)
    private String preference; // 'Primary', 'Secondary'

    @Column(name = "operational_notes", columnDefinition = "TEXT")
    private String operationalNotes;

    @Column(length = 20)
    private String status = "Active"; // 'Active', 'Inactive'

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
