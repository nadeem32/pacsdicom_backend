package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.DicomRoutingRule;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.DicomRoutingRuleRepository;
import com.medisync.repository.ModalityRepository;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/routing-rules")
@CrossOrigin(origins = "*")
public class RoutingController {

    @Autowired
    private DicomRoutingRuleRepository routingRuleRepository;

    @PostConstruct
    public void seedDefaultRule() {
        if (routingRuleRepository.count() == 0) {
            DicomRoutingRule rule = new DicomRoutingRule();
            rule.setRuleName("Forward MR to Central PACS");
            rule.setModality("MR");
            rule.setSourceAet("MR_SCANNER");
            rule.setDestinationName("Central Archive Server");
            rule.setDestinationAet("CENTRAL_PACS");
            rule.setDestinationIp("192.168.1.100");
            rule.setDestinationPort(104);
            rule.setIsActive(true);
            routingRuleRepository.save(rule);
        }
    }

    @Autowired
    private ModalityRepository modalityRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<DicomRoutingRule> getAllRules() {
        return routingRuleRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createRule(@RequestBody DicomRoutingRule rule, HttpServletRequest request) {
        if (rule.getSourceAet() == null || rule.getSourceAet().trim().isEmpty()) {
            rule.setSourceAet("*");
        }

        // Validate modality code if provided
        if (rule.getModality() != null && !rule.getModality().isEmpty() && !modalityRepository.existsById(rule.getModality())) {
            return ResponseEntity.badRequest().body("Modality '" + rule.getModality() + "' does not exist.");
        }

        DicomRoutingRule savedRule = routingRuleRepository.save(rule);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "DICOM Routing Rule configured: " + savedRule.getRuleName() + " -> " + savedRule.getDestinationAet() + " (" + savedRule.getDestinationIp() + ":" + savedRule.getDestinationPort() + ")", 
                savedRule.getId().toString(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedRule);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRule(@PathVariable Integer id, HttpServletRequest request) {
        if (!routingRuleRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        DicomRoutingRule rule = routingRuleRepository.findById(id).orElse(null);
        routingRuleRepository.deleteById(id);

        if (rule != null) {
            AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                    "DICOM Routing Rule deleted: " + rule.getRuleName(), 
                    rule.getId().toString(), "WARNING");
            auditLogRepository.save(log);
        }

        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRule(@PathVariable Integer id, @RequestBody DicomRoutingRule ruleDetails, HttpServletRequest request) {
        if (ruleDetails.getSourceAet() == null || ruleDetails.getSourceAet().trim().isEmpty()) {
            ruleDetails.setSourceAet("*");
        }

        return routingRuleRepository.findById(id)
                .map(rule -> {
                    rule.setRuleName(ruleDetails.getRuleName());
                    rule.setModality(ruleDetails.getModality());
                    rule.setSourceAet(ruleDetails.getSourceAet());
                    rule.setDestinationName(ruleDetails.getDestinationName());
                    rule.setDestinationAet(ruleDetails.getDestinationAet());
                    rule.setDestinationIp(ruleDetails.getDestinationIp());
                    rule.setDestinationPort(ruleDetails.getDestinationPort());
                    rule.setDestinationFolderPath(ruleDetails.getDestinationFolderPath());
                    rule.setArchiveFolderPath(ruleDetails.getArchiveFolderPath());
                    rule.setIsActive(ruleDetails.getIsActive());

                    DicomRoutingRule updated = routingRuleRepository.save(rule);

                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "DICOM Routing Rule updated: " + updated.getRuleName() + " - Status: " + (Boolean.TRUE.equals(updated.getIsActive()) ? "Active" : "Inactive"), 
                            updated.getId().toString(), "INFO");
                    auditLogRepository.save(log);

                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
