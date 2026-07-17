package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "notification_queue")
@Data
public class NotificationQueue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "report_id", length = 50)
    private String reportId;

    @Column(name = "patient_mrn", length = 50)
    private String patientMrn;

    @Column(name = "recipient_contact", nullable = false, length = 100)
    private String recipientContact;

    @Column(nullable = false, length = 20)
    private String channel; // 'SMS', 'Email', 'WhatsApp'

    @Column(name = "message_body", nullable = false, columnDefinition = "TEXT")
    private String messageBody;

    @Column(length = 20)
    private String status = "Pending"; // 'Pending', 'Sent', 'Failed'

    private Integer attempts = 0;

    @Column(name = "last_attempt")
    private OffsetDateTime lastAttempt;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
