package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.TestSetup;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.ModalityRepository;
import com.medisync.repository.TestSetupRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/test-setups")
@CrossOrigin(origins = "*")
public class TestSetupController {

    @Autowired
    private TestSetupRepository testSetupRepository;

    @Autowired
    private ModalityRepository modalityRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<TestSetup> getAllTestSetups() {
        return testSetupRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createTestSetup(@RequestBody TestSetup testSetup, HttpServletRequest request) {
        if (testSetupRepository.existsById(testSetup.getCpt())) {
            return ResponseEntity.badRequest().body("CPT Code already exists.");
        }

        // Validate modality code
        if (!modalityRepository.existsById(testSetup.getModality())) {
            return ResponseEntity.badRequest().body("Modality '" + testSetup.getModality() + "' does not exist. Please register the modality first.");
        }

        TestSetup savedTestSetup = testSetupRepository.save(testSetup);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Test setup registered: CPT " + savedTestSetup.getCpt() + " (" + savedTestSetup.getName() + ")", 
                savedTestSetup.getCpt(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedTestSetup);
    }

    @PutMapping("/{cpt}")
    public ResponseEntity<?> updateTestSetup(@PathVariable String cpt, @RequestBody TestSetup testSetupDetails, HttpServletRequest request) {
        return testSetupRepository.findById(cpt)
                .map(testSetup -> {
                    testSetup.setName(testSetupDetails.getName());
                    testSetup.setCategory(testSetupDetails.getCategory());
                    testSetup.setModality(testSetupDetails.getModality());
                    testSetup.setPrice(testSetupDetails.getPrice());
                    testSetup.setTat(testSetupDetails.getTat());
                    testSetup.setStatus(testSetupDetails.getStatus());
                    
                    TestSetup updated = testSetupRepository.save(testSetup);
                    
                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "Test setup updated: CPT " + updated.getCpt() + " (" + updated.getName() + ") - Status: " + updated.getStatus(), 
                            updated.getCpt(), "INFO");
                    auditLogRepository.save(log);
                    
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
