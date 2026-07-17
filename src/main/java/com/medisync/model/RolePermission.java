package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "role_permissions")
@Data
public class RolePermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String role; // e.g. "Administrator", "Receptionist", "Supervisor"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String allowedTabs; // Comma-separated list of tab keys, e.g. "patients,orders,changePassword"
}
