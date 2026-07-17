package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.Patient;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.PatientRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "*")
public class PatientController {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createPatient(@RequestBody Patient patient, HttpServletRequest request) {
        if (patientRepository.existsByMrn(patient.getMrn())) {
            return ResponseEntity.badRequest().body("Medical Record Number (MRN) already exists.");
        }

        Patient savedPatient = patientRepository.save(patient);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CLINICAL", 
                "Patient registered: " + savedPatient.getName() + " (MRN: " + savedPatient.getMrn() + ")", 
                savedPatient.getMrn(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedPatient);
    }

    @DeleteMapping("/mrn/{mrn}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> deletePatient(@PathVariable String mrn, HttpServletRequest request) {
        if (!patientRepository.existsByMrn(mrn)) {
            return ResponseEntity.notFound().build();
        }
        
        Patient patient = patientRepository.findByMrn(mrn).orElse(null);
        patientRepository.deleteByMrn(mrn);
        
        if (patient != null) {
            AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CLINICAL", 
                    "Patient cancelled/deleted: " + patient.getName() + " (MRN: " + patient.getMrn() + ")", 
                    patient.getMrn(), "WARNING");
            auditLogRepository.save(log);
        }
        
        return ResponseEntity.ok().body(java.util.Map.of("message", "Patient deleted successfully."));
    }

    @PutMapping("/mrn/{mrn}")
    public ResponseEntity<?> updatePatient(@PathVariable String mrn, @RequestBody Patient patientDetails, HttpServletRequest request) {
        return patientRepository.findByMrn(mrn).map(patient -> {
            patient.setName(patientDetails.getName());
            patient.setGender(patientDetails.getGender());
            patient.setDob(patientDetails.getDob());
            patient.setPhone(patientDetails.getPhone());
            patient.setEmail(patientDetails.getEmail());
            patient.setSyncStatus(patientDetails.getSyncStatus());
            patient.setEmrId(patientDetails.getEmrId());
            patient.setCnicCard(patientDetails.getCnicCard());
            
            Patient updatedPatient = patientRepository.save(patient);
            
            AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CLINICAL", 
                    "Patient updated: " + updatedPatient.getName() + " (MRN: " + updatedPatient.getMrn() + ")", 
                    updatedPatient.getMrn(), "INFO");
            auditLogRepository.save(log);
            
            return ResponseEntity.ok(updatedPatient);
        }).orElse(ResponseEntity.notFound().build());
    }
}
