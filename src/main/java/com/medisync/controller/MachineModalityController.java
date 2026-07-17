package com.medisync.controller;

import com.medisync.model.MachineModality;
import com.medisync.repository.MachineModalityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/machines/{machineId}/modalities")
@CrossOrigin(origins = "*")
public class MachineModalityController {

    @Autowired
    private MachineModalityRepository machineModalityRepository;

    @GetMapping
    public List<MachineModality> getMachineModalities(@PathVariable String machineId) {
        return machineModalityRepository.findByMachineId(machineId);
    }

    @PostMapping
    @Transactional
    public List<MachineModality> saveMachineModalities(@PathVariable String machineId, @RequestBody List<MachineModality> modalities) {
        machineModalityRepository.deleteByMachineId(machineId);
        for (MachineModality m : modalities) {
            m.setId(null);
            m.setMachineId(machineId);
        }
        return machineModalityRepository.saveAll(modalities);
    }
}
