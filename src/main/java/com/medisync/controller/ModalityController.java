package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.Modality;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.ModalityRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/modalities")
@CrossOrigin(origins = "*")
public class ModalityController {

    @Autowired
    private ModalityRepository modalityRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<Modality> getAllModalities() {
        return modalityRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createModality(@RequestBody Modality modality, HttpServletRequest request) {
        if (modalityRepository.existsById(modality.getCode())) {
            return ResponseEntity.badRequest().body("Modality code already exists.");
        }

        Modality savedModality = modalityRepository.save(modality);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Modality registered: " + savedModality.getCode() + " (" + savedModality.getName() + ")", 
                savedModality.getCode(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedModality);
    }

    @PutMapping("/{code}")
    public ResponseEntity<?> updateModality(@PathVariable String code, @RequestBody Modality modality, HttpServletRequest request) {
        return modalityRepository.findById(code)
                .map(existing -> {
                    existing.setName(modality.getName());
                    existing.setCategory(modality.getCategory());
                    existing.setDepartment(modality.getDepartment());
                    existing.setAeTitle(modality.getAeTitle());
                    existing.setDescription(modality.getDescription());
                    existing.setStatus(modality.getStatus()); // 'Active' or 'Inactive'
                    Modality saved = modalityRepository.save(existing);

                    // Audit Log
                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "Modality updated: " + saved.getCode() + " (Status: " + saved.getStatus() + ")", 
                            saved.getCode(), "INFO");
                    auditLogRepository.save(log);

                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<?> deleteModality(@PathVariable String code, HttpServletRequest request) {
        return modalityRepository.findById(code)
                .map(existing -> {
                    modalityRepository.delete(existing);

                    // Audit Log
                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "Modality deleted: " + code, 
                            code, "WARNING");
                    auditLogRepository.save(log);

                    return ResponseEntity.ok().body(java.util.Map.of("message", "Modality deleted successfully"));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
