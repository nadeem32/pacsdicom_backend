package com.medisync.controller;

import com.medisync.model.DicomArchiveManifest;
import com.medisync.repository.DicomArchiveManifestRepository;
import com.medisync.service.DicomArchiveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/archive-manifests")
@CrossOrigin(origins = "*")
public class DicomArchiveController {

    @Autowired
    private DicomArchiveManifestRepository archiveManifestRepository;

    @Autowired
    private DicomArchiveService archiveService;

    @GetMapping
    public List<DicomArchiveManifest> getAllArchiveManifests() {
        return archiveManifestRepository.findAll();
    }

    @PostMapping("/revert/{accession}")
    public ResponseEntity<?> revertArchive(@PathVariable String accession) {
        try {
            archiveService.revertFilesForAccession(accession);
            return ResponseEntity.ok().body("Accession " + accession + " files reverted successfully to second server.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to revert: " + e.getMessage());
        }
    }

    @PostMapping("/archive-again/{accession}")
    public ResponseEntity<?> archiveAgain(@PathVariable String accession) {
        try {
            archiveService.archiveAgainFilesForAccession(accession);
            return ResponseEntity.ok().body("Accession " + accession + " files archived again successfully.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to archive: " + e.getMessage());
        }
    }

    @PostMapping("/archive-again/bulk")
    public ResponseEntity<?> archiveAgainBulk(@RequestBody List<String> accessions) {
        try {
            for (String accession : accessions) {
                archiveService.archiveAgainFilesForAccession(accession);
            }
            return ResponseEntity.ok().body("Bulk re-archived successfully.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to bulk re-archive: " + e.getMessage());
        }
    }
}
