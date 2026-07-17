package com.medisync.controller;

import com.medisync.model.NotificationQueue;
import com.medisync.model.Report;
import com.medisync.repository.NotificationQueueRepository;
import com.medisync.repository.ReportRepository;
import com.medisync.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "*")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private NotificationQueueRepository notificationQueueRepository;

    @GetMapping
    public List<Report> getAllReports() {
        return reportRepository.findAll();
    }

    @GetMapping("/accession/{accession}")
    public ResponseEntity<?> getReportByAccession(@PathVariable String accession) {
        return reportRepository.findByAccession(accession)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/draft")
    public ResponseEntity<?> saveDraft(@RequestBody Report report) {
        try {
            Report saved = reportService.saveDraft(report);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to save report draft: " + e.getMessage());
        }
    }

    @PostMapping("/sign")
    public ResponseEntity<?> signReport(
            @RequestParam("accession") String accession,
            @RequestParam("radiologist") String radiologist
    ) {
        try {
            Report signed = reportService.signReport(accession, radiologist);
            return ResponseEntity.ok(signed);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to sign report: " + e.getMessage());
        }
    }

    // Endpoint for Notification Dashboard
    @GetMapping("/notifications")
    public List<NotificationQueue> getNotificationQueue() {
        return notificationQueueRepository.findAll();
    }
}
