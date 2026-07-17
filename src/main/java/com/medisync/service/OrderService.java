package com.medisync.service;

import com.medisync.model.AuditLog;
import com.medisync.model.PatientOrder;
import com.medisync.model.Study;
import com.medisync.model.TestSetup;
import com.medisync.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class OrderService {

    @Autowired
    private PatientOrderRepository orderRepository;

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private TestSetupRepository testSetupRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private WorklistFileService worklistFileService;

    @Transactional
    public PatientOrder createOrder(PatientOrder order, String ipAddress, String operator, String role) {
        // 1. Save patient_order record
        if (order.getId() == null || order.getId().isEmpty()) {
            order.setId("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        
        PatientOrder savedOrder = orderRepository.save(order);

        // 2. Fetch CPT test setup for modality mappings
        TestSetup testSetup = testSetupRepository.findById(order.getCptCode()).orElse(null);
        String modality = (testSetup != null) ? testSetup.getModality() : "OT";
        String procedureName = (testSetup != null) ? testSetup.getName() : "Procedure";
        String category = (testSetup != null) ? testSetup.getCategory() : "General";

        // 3. Generate Study Instance UID if missing
        // 1.2.826.0.1.3680043.8.1963. = standard dummy root UID
        String studyUid = "1.2.826.0.1.3680043.8.1963." + System.currentTimeMillis() + "." + (Math.floor(Math.random() * 100000));

        // 4. Create and save Study
        Study study = new Study();
        study.setAccession(savedOrder.getAccession());
        study.setPatientMrn(savedOrder.getPatientMrn());
        study.setModality(modality);
        study.setBodyPart(category);
        study.setDescription(procedureName);
        study.setStatus("Scheduled");
        study.setStudyInstanceUid(studyUid);
        study.setScheduledDate(savedOrder.getScheduledDateTime().toLocalDate());
        studyRepository.save(study);

        // 5. Generate Audits
        String op = (operator != null && !operator.trim().isEmpty()) ? operator : "system";
        String r = (role != null && !role.trim().isEmpty()) ? role : "Technician";

        AuditLog orderAudit = new AuditLog();
        orderAudit.setCategory("CLINICAL");
        orderAudit.setOperator(op);
        orderAudit.setRole(r);
        orderAudit.setDescription("Patient order generated: MRN " + savedOrder.getPatientMrn() + ", Accession: " + savedOrder.getAccession());
        orderAudit.setTarget(savedOrder.getId());
        orderAudit.setIpAddress(ipAddress);
        orderAudit.setSeverity("INFO");
        orderAudit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(orderAudit);

        AuditLog studyAudit = new AuditLog();
        studyAudit.setCategory("CLINICAL");
        studyAudit.setOperator(op);
        studyAudit.setRole(r);
        studyAudit.setDescription("Clinical Study scheduled for Accession: " + study.getAccession() + " (" + study.getDescription() + ")");
        studyAudit.setTarget(study.getAccession());
        studyAudit.setIpAddress(ipAddress);
        studyAudit.setSeverity("INFO");
        studyAudit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(studyAudit);

        // Trigger local file-based worklist generation (XML format) if configured
        worklistFileService.generateWorklistFiles(savedOrder);

        return savedOrder;
    }

    @Transactional
    public PatientOrder updateOrder(String id, PatientOrder order, String ipAddress, String operator, String role) {
        PatientOrder existing = orderRepository.findById(id).orElse(null);
        if (existing == null) {
            return null;
        }

        String oldAccession = existing.getAccession();

        existing.setPatientMrn(order.getPatientMrn());
        existing.setCptCode(order.getCptCode());
        existing.setMachineId(order.getMachineId());
        existing.setPriority(order.getPriority());
        existing.setScheduledDateTime(order.getScheduledDateTime());
        existing.setAccession(order.getAccession());
        existing.setIndication(order.getIndication());
        existing.setStatus(order.getStatus());

        PatientOrder savedOrder = orderRepository.save(existing);

        // Fetch CPT test setup for modality mappings
        TestSetup testSetup = testSetupRepository.findById(order.getCptCode()).orElse(null);
        String modality = (testSetup != null) ? testSetup.getModality() : "OT";
        String procedureName = (testSetup != null) ? testSetup.getName() : "Procedure";
        String category = (testSetup != null) ? testSetup.getCategory() : "General";

        // Update Study details
        Study study = studyRepository.findById(oldAccession).orElse(null);
        if (study != null) {
            if (!oldAccession.equals(savedOrder.getAccession())) {
                studyRepository.delete(study);
                study.setAccession(savedOrder.getAccession());
            }
            study.setPatientMrn(savedOrder.getPatientMrn());
            study.setModality(modality);
            study.setBodyPart(category);
            study.setDescription(procedureName);
            study.setScheduledDate(savedOrder.getScheduledDateTime().toLocalDate());
            study.setStatus(savedOrder.getStatus());
            studyRepository.save(study);
        }

        // Audits
        String op = (operator != null && !operator.trim().isEmpty()) ? operator : "system";
        String r = (role != null && !role.trim().isEmpty()) ? role : "Technician";

        AuditLog orderAudit = new AuditLog();
        orderAudit.setCategory("CLINICAL");
        orderAudit.setOperator(op);
        orderAudit.setRole(r);
        orderAudit.setDescription("Patient order updated: MRN " + savedOrder.getPatientMrn() + ", Accession: " + savedOrder.getAccession());
        orderAudit.setTarget(savedOrder.getId());
        orderAudit.setIpAddress(ipAddress);
        orderAudit.setSeverity("INFO");
        orderAudit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(orderAudit);

        // Trigger local file-based worklist generation (XML format) if configured
        worklistFileService.generateWorklistFiles(savedOrder);

        return savedOrder;
    }

    @Transactional
    public boolean deleteOrder(String id, String ipAddress, String operator, String role) {
        PatientOrder existing = orderRepository.findById(id).orElse(null);
        if (existing == null) {
            return false;
        }

        // Delete associated study FIRST to avoid foreign key/referential constraint violations
        studyRepository.findById(existing.getAccession()).ifPresent(study -> {
            studyRepository.delete(study);
        });

        // Now delete the parent patient order
        orderRepository.delete(existing);

        // Audit Log
        String op = (operator != null && !operator.trim().isEmpty()) ? operator : "system";
        String r = (role != null && !role.trim().isEmpty()) ? role : "Technician";

        AuditLog orderAudit = new AuditLog();
        orderAudit.setCategory("CLINICAL");
        orderAudit.setOperator(op);
        orderAudit.setRole(r);
        orderAudit.setDescription("Patient order cancelled/deleted: Accession: " + existing.getAccession());
        orderAudit.setTarget(existing.getId());
        orderAudit.setIpAddress(ipAddress);
        orderAudit.setSeverity("WARNING");
        orderAudit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(orderAudit);

        return true;
    }
}
