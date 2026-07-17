package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "test_setups")
@Data
public class TestSetup {

    @Id
    @Column(length = 20)
    private String cpt; // CPT Code, e.g., '70450'

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 100)
    private String category;

    @Column(nullable = false, length = 10)
    private String modality; // Code referencing modalities.code

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer tat; // Turnaround time in hours

    @Column(length = 20)
    private String status = "Active"; // 'Active', 'Inactive'

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
