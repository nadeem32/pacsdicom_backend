package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.MachineCptLink;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.MachineCptLinkRepository;
import com.medisync.repository.MachineRepository;
import com.medisync.repository.TestSetupRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/links")
@CrossOrigin(origins = "*")
public class LinkController {

    @Autowired
    private MachineCptLinkRepository linkRepository;

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private TestSetupRepository testSetupRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<MachineCptLink> getAllLinks() {
        return linkRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createLink(@RequestBody MachineCptLink link, HttpServletRequest request) {
        // Validate machine exists
        if (!machineRepository.existsById(link.getMachineId())) {
            return ResponseEntity.badRequest().body("Machine '" + link.getMachineId() + "' does not exist.");
        }

        // Validate CPT setup exists
        if (!testSetupRepository.existsById(link.getCptCode())) {
            return ResponseEntity.badRequest().body("CPT Code '" + link.getCptCode() + "' does not exist.");
        }

        // Enforce unique constraint
        if (linkRepository.existsByMachineIdAndCptCode(link.getMachineId(), link.getCptCode())) {
            return ResponseEntity.badRequest().body("A link between machine '" + link.getMachineId() + "' and CPT '" + link.getCptCode() + "' already exists.");
        }

        MachineCptLink savedLink = linkRepository.save(link);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Machine CPT mapping saved: Machine " + savedLink.getMachineId() + " -> CPT " + savedLink.getCptCode() + " (" + savedLink.getPreference() + ")", 
                savedLink.getMachineId(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedLink);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteLink(@PathVariable Integer id, HttpServletRequest request) {
        if (!linkRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        MachineCptLink link = linkRepository.findById(id).orElse(null);
        linkRepository.deleteById(id);

        if (link != null) {
            AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                    "Machine CPT mapping deleted: Machine " + link.getMachineId() + " -> CPT " + link.getCptCode(), 
                    link.getMachineId(), "WARNING");
            auditLogRepository.save(log);
        }

        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateLink(@PathVariable Integer id, @RequestBody MachineCptLink linkDetails, HttpServletRequest request) {
        return linkRepository.findById(id)
                .map(link -> {
                    // Update fields
                    link.setPreference(linkDetails.getPreference());
                    link.setOperationalNotes(linkDetails.getOperationalNotes());
                    link.setStatus(linkDetails.getStatus());
                    
                    MachineCptLink updated = linkRepository.save(link);
                    
                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "Machine CPT mapping updated: Machine " + updated.getMachineId() + " -> CPT " + updated.getCptCode() + " - Status: " + updated.getStatus(), 
                            updated.getMachineId(), "INFO");
                    auditLogRepository.save(log);
                    
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
