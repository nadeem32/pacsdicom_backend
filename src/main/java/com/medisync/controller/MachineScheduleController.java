package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.MachineSchedule;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.MachineScheduleRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/machine-schedules")
@CrossOrigin(origins = "*")
public class MachineScheduleController {

    @Autowired
    private MachineScheduleRepository machineScheduleRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<MachineSchedule> getAllSchedules() {
        return machineScheduleRepository.findAll();
    }

    @GetMapping("/{machineId}")
    public ResponseEntity<MachineSchedule> getScheduleByMachine(@PathVariable String machineId) {
        return machineScheduleRepository.findById(machineId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> saveSchedule(@RequestBody MachineSchedule schedule, HttpServletRequest request) {
        MachineSchedule saved = machineScheduleRepository.save(schedule);

        // Generate Audit Log
        AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                "Machine Schedule configured/updated for machine: " + saved.getMachineId() + " (Slots: " + saved.getMaxPerDay() + ")", 
                saved.getMachineId(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{machineId}")
    public ResponseEntity<?> deleteSchedule(@PathVariable String machineId, HttpServletRequest request) {
        return machineScheduleRepository.findById(machineId)
                .map(existing -> {
                    machineScheduleRepository.delete(existing);

                    // Generate Audit Log
                    AuditLog log = com.medisync.util.AuditHelper.createAuditLog(request, "CONFIGURATION", 
                            "Machine Schedule deleted for machine: " + machineId, 
                            machineId, "WARNING");
                    auditLogRepository.save(log);

                    return ResponseEntity.ok().body(java.util.Map.of("message", "Machine Schedule deleted successfully"));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
