package com.medisync.controller;

import com.medisync.model.DicomAnonymizationRecord;
import com.medisync.model.Report;
import com.medisync.repository.DicomAnonymizationRecordRepository;
import com.medisync.service.DicomAnonymizerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/anonymizer")
@CrossOrigin(origins = "*")
public class DicomAnonymizerController {

    @Autowired
    private DicomAnonymizerService anonymizerService;

    @Autowired
    private DicomAnonymizationRecordRepository anonymizationRecordRepository;

    @GetMapping("/search")
    public List<Report> searchReports(@RequestParam("keyword") String keyword) {
        return anonymizerService.searchReportsByDisease(keyword);
    }

    @PostMapping("/export")
    public ResponseEntity<?> exportAnonymized(@RequestBody Map<String, String> request) {
        String accession = request.get("accession");
        String keyword = request.get("keyword");
        String destinationFolder = request.get("destinationFolder");

        if (accession == null || accession.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Accession number is required.");
        }

        try {
            List<DicomAnonymizationRecord> records = anonymizerService.anonymizeAccession(accession, keyword, destinationFolder);
            if (records.isEmpty()) {
                return ResponseEntity.badRequest().body("No file records found to anonymize for accession: " + accession);
            }
            return ResponseEntity.ok(records);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Anonymization failed: " + e.getMessage());
        }
    }

    @GetMapping("/records")
    public List<DicomAnonymizationRecord> getAllAnonymizedRecords() {
        return anonymizationRecordRepository.findAll();
    }
}
