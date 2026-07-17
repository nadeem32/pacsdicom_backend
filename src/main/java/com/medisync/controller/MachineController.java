package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.Machine;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.ImageArchiveManifestRepository;
import com.medisync.repository.MachineRepository;
import com.medisync.repository.ModalityRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/machines")
@CrossOrigin(origins = "*")
public class MachineController {

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private ModalityRepository modalityRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private ImageArchiveManifestRepository manifestRepository;

    @Autowired
    private com.medisync.service.WorklistFileService worklistFileService;

    @GetMapping
    public List<Machine> getAllMachines() {
        return machineRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createMachine(@RequestBody Machine machine, HttpServletRequest request) {
        // Validate modality code first
        if (machine.getModality() == null || !modalityRepository.existsById(machine.getModality())) {
            return ResponseEntity.badRequest().body("Modality '" + machine.getModality() + "' does not exist. Please register the modality first.");
        }

        // Auto generate Machine ID if not provided
        if (machine.getId() == null || machine.getId().trim().isEmpty()) {
            String modality = machine.getModality().toUpperCase();
            int rand = (int)(Math.random() * 9000) + 1000;
            String generatedId = "MC-" + modality + "-" + rand;
            while (machineRepository.existsById(generatedId)) {
                rand = (int)(Math.random() * 9000) + 1000;
                generatedId = "MC-" + modality + "-" + rand;
            }
            machine.setId(generatedId);
        } else {
            if (machineRepository.existsById(machine.getId())) {
                return ResponseEntity.badRequest().body("Machine ID already exists.");
            }
        }

        if (machine.getStationAe() == null || machine.getStationAe().trim().isEmpty()) {
            machine.setStationAe(machine.getAetitle() != null ? machine.getAetitle() : "GENERIC_STATION");
        }

        Machine savedMachine = machineRepository.save(machine);

        // Generate test XML worklist file for connection validation
        worklistFileService.generateTestWorklistFile(savedMachine);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Machine node configured: " + savedMachine.getName() + " (AETitle: " + savedMachine.getAetitle() + ")", 
                savedMachine.getId(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedMachine);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateMachine(@PathVariable String id, @RequestBody Machine machine, HttpServletRequest request) {
        if (!machineRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        if (machine.getStationAe() == null || machine.getStationAe().trim().isEmpty()) {
            machine.setStationAe(machine.getAetitle() != null ? machine.getAetitle() : "GENERIC_STATION");
        }
        
        machine.setId(id);
        Machine updated = machineRepository.save(machine);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Machine node updated: " + updated.getName() + " (AETitle: " + updated.getAetitle() + ")", 
                updated.getId(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMachine(@PathVariable String id, HttpServletRequest request) {
        if (!machineRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        machineRepository.deleteById(id);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Machine node deleted: " + id, id, "WARNING");
        auditLogRepository.save(log);

        return ResponseEntity.ok().body("Machine deleted successfully.");
    }

    @GetMapping("/received-counts")
    public ResponseEntity<?> getReceivedImagesCounts() {
        List<Machine> machines = machineRepository.findAll();
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (Machine m : machines) {
            int count = 0;
            if (m.getReceivedImagesFolder() != null && !m.getReceivedImagesFolder().trim().isEmpty()) {
                java.io.File folder = new java.io.File(m.getReceivedImagesFolder(), m.getId());
                if (folder.exists() && folder.isDirectory()) {
                    java.io.File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".dcm"));
                    if (files != null) {
                        count = files.length;
                    }
                }
            }
            counts.put(m.getId(), count);
        }
        return ResponseEntity.ok(counts);
    }

    @GetMapping("/{id}/received-files")
    public ResponseEntity<?> getReceivedFiles(@PathVariable String id) {
        if (!machineRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        List<com.medisync.model.ImageArchiveManifest> manifests = manifestRepository.findAll();
        List<com.medisync.model.ImageArchiveManifest> filtered = new java.util.ArrayList<>();
        
        String forwardSlashSeg = "/" + id + "/";
        String backSlashSeg = "\\" + id + "\\";
        
        for (com.medisync.model.ImageArchiveManifest manifest : manifests) {
            String path = manifest.getFilePath();
            if (path != null && (path.contains(forwardSlashSeg) || path.contains(backSlashSeg))) {
                filtered.add(manifest);
            }
        }
        return ResponseEntity.ok(filtered);
    }
}
