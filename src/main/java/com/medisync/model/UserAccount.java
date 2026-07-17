package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_accounts")
@Data
public class UserAccount {
    
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 50)
    private String role; // 'Administrator', 'Radiologist', 'Technician', 'Referring Physician'

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(length = 100, unique = true)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(length = 100)
    private String specialty;

    @Column(name = "cnic_card", length = 50)
    private String cnicCard;

    @Column(length = 20)
    private String status = "Active"; // 'Active', 'Suspended'

    @Column(name = "allowed_tabs", length = 1024)
    private String allowedTabs;

    @Column(name = "assigned_modalities", length = 512)
    private String assignedModalities;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
