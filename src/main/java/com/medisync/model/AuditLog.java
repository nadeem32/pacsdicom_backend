package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "audit_logs")
@Data
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(insertable = false, updatable = false)
    private OffsetDateTime timestamp = OffsetDateTime.now();

    @Column(nullable = false, length = 50)
    private String category; // e.g., 'SECURITY', 'ACCESS', 'DOWNLOAD', 'DELETE', 'EXPORT'

    @Column(nullable = false, length = 50)
    private String operator;

    @Column(length = 50)
    private String role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(length = 100)
    private String target;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(nullable = false, length = 20)
    private String severity; // 'INFO', 'WARNING', 'CRITICAL'

    @Column(name = "payload_hash", length = 64)
    private String payloadHash;
}
