package com.medisync.controller;

import com.medisync.model.MachineTagProcessing;
import com.medisync.repository.MachineTagProcessingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/machines/{machineId}/tag-processings")
@CrossOrigin(origins = "*")
public class MachineTagProcessingController {

    @Autowired
    private MachineTagProcessingRepository machineTagProcessingRepository;

    @GetMapping
    public List<MachineTagProcessing> getTagProcessings(@PathVariable String machineId) {
        return machineTagProcessingRepository.findByMachineId(machineId);
    }

    @PostMapping
    @Transactional
    public List<MachineTagProcessing> saveTagProcessings(@PathVariable String machineId, @RequestBody List<MachineTagProcessing> processings) {
        machineTagProcessingRepository.deleteByMachineId(machineId);
        for (MachineTagProcessing p : processings) {
            p.setId(null);
            p.setMachineId(machineId);
        }
        return machineTagProcessingRepository.saveAll(processings);
    }

    @DeleteMapping
    @Transactional
    public ResponseEntity<?> deleteAllTagProcessings(@PathVariable String machineId) {
        machineTagProcessingRepository.deleteByMachineId(machineId);
        return ResponseEntity.ok().body("All tag processings deleted.");
    }
}
