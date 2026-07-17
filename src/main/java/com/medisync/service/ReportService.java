package com.medisync.service;

import com.medisync.model.AuditLog;
import com.medisync.model.NotificationQueue;
import com.medisync.model.Patient;
import com.medisync.model.Report;
import com.medisync.model.Study;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.NotificationQueueRepository;
import com.medisync.repository.PatientRepository;
import com.medisync.repository.ReportRepository;
import com.medisync.repository.StudyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReportService {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private NotificationQueueRepository notificationQueueRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private DicomArchiveService archiveService;

    @Transactional
    public Report saveDraft(Report report) {
        if (report.getId() == null || report.getId().isEmpty()) {
            report.setId("REP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        report.setStatus("Draft");
        
        // Try to pre-populate details from study if available
        Optional<Study> studyOpt = studyRepository.findByAccession(report.getAccession());
        if (studyOpt.isPresent()) {
            Study study = studyOpt.get();
            report.setPatientMrn(study.getPatientMrn());
            report.setModality(study.getModality());
            report.setStudyDate(study.getStudyDate());
            if (study.getStatus().equals("Scheduled") || study.getStatus().equals("Completed")) {
                study.setStatus("In Progress");
                studyRepository.save(study);
            }
        }
        
        return reportRepository.save(report);
    }

    @Transactional
    public Report signReport(String accession, String radiologistName) {
        Optional<Report> reportOpt = reportRepository.findByAccession(accession);
        Report report;
        
        if (reportOpt.isPresent()) {
            report = reportOpt.get();
        } else {
            // Create a new report if none exists
            report = new Report();
            report.setId("REP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            report.setAccession(accession);
            
            Optional<Study> studyOpt = studyRepository.findByAccession(accession);
            if (studyOpt.isPresent()) {
                Study study = studyOpt.get();
                report.setPatientMrn(study.getPatientMrn());
                report.setModality(study.getModality());
                report.setStudyDate(study.getStudyDate());
                report.setClinicalHistory("Scheduled Exam: " + study.getDescription());
            }
        }

        // 1. Set report status to 'Signed'
        report.setStatus("Signed");
        report.setRadiologist(radiologistName);
        report.setSignedBy(radiologistName);
        report.setSignedAt(OffsetDateTime.now());
        Report savedReport = reportRepository.save(report);

        // 2. Update the study status to 'Reported'
        Optional<Study> studyOpt = studyRepository.findByAccession(accession);
        if (studyOpt.isPresent()) {
            Study study = studyOpt.get();
            study.setStatus("Reported");
            studyRepository.save(study);
        }

        // 2.5 Auto-move DICOM images from Second Server to Archive folder
        try {
            archiveService.archiveFilesForAccession(accession, report.getModality());
        } catch (Exception e) {
            System.err.println("Failed to automatically archive files for accession " + accession + ": " + e.getMessage());
        }

        // Fetch patient details for notification routing
        String patientName = "Patient";
        String phone = "";
        String email = "";
        if (report.getPatientMrn() != null) {
            Optional<Patient> patientOpt = patientRepository.findByMrn(report.getPatientMrn());
            if (patientOpt.isPresent()) {
                Patient patient = patientOpt.get();
                patientName = patient.getName();
                phone = patient.getPhone();
                email = patient.getEmail();
            }
        }

        // 3. Create and enqueue notification records
        String messageBody = String.format("Dear %s, your radiology report for accession %s (%s) has been signed by Dr. %s. Findings: %s. Impression: %s.",
                patientName, report.getAccession(), report.getModality() != null ? report.getModality() : "XR", radiologistName, 
                report.getFindings() != null ? report.getFindings() : "No significant findings", 
                report.getImpression() != null ? report.getImpression() : "Normal study");

        // Enqueue WhatsApp if phone exists
        if (phone != null && !phone.isEmpty()) {
            NotificationQueue waNotification = new NotificationQueue();
            waNotification.setReportId(savedReport.getId());
            waNotification.setPatientMrn(savedReport.getPatientMrn());
            waNotification.setRecipientContact(phone);
            waNotification.setChannel("WhatsApp");
            waNotification.setMessageBody(messageBody);
            waNotification.setStatus("Pending");
            notificationQueueRepository.save(waNotification);
            NotificationQueue smsNotification = new NotificationQueue();
            smsNotification.setReportId(savedReport.getId());
            smsNotification.setPatientMrn(savedReport.getPatientMrn());
            smsNotification.setRecipientContact(phone);
            smsNotification.setChannel("SMS");
            smsNotification.setMessageBody(messageBody);
            smsNotification.setStatus("Pending");
            notificationQueueRepository.save(smsNotification);
        }

        // Enqueue Email if email exists
        if (email != null && !email.isEmpty()) {
            NotificationQueue emailNotification = new NotificationQueue();
            emailNotification.setReportId(savedReport.getId());
            emailNotification.setPatientMrn(savedReport.getPatientMrn());
            emailNotification.setRecipientContact(email);
            emailNotification.setChannel("Email");
            emailNotification.setMessageBody(messageBody);
            emailNotification.setStatus("Pending");
            notificationQueueRepository.save(emailNotification);
        }

        // Audit Log
        AuditLog audit = new AuditLog();
        audit.setCategory("CLINICAL");
        audit.setOperator(radiologistName);
        audit.setRole("Radiologist");
        audit.setDescription("Radiology Report Signed for accession: " + accession + ". Report status set to 'Signed'. Study status set to 'Reported'.");
        audit.setTarget(savedReport.getId());
        audit.setIpAddress("localhost");
        audit.setSeverity("INFO");
        audit.setTimestamp(OffsetDateTime.now());
        auditLogRepository.save(audit);

        return savedReport;
    }
}
