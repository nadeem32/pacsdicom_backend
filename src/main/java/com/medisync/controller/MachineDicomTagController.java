package com.medisync.controller;

import com.medisync.model.DicomTag;
import com.medisync.model.MachineDicomTag;
import com.medisync.repository.DicomTagRepository;
import com.medisync.repository.MachineDicomTagRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/machines/{machineId}/dicom-tags")
@CrossOrigin(origins = "*")
public class MachineDicomTagController {

    @Autowired
    private MachineDicomTagRepository machineDicomTagRepository;

    @Autowired
    private DicomTagRepository dicomTagRepository;

    @GetMapping
    public List<MachineDicomTag> getMachineTags(@PathVariable String machineId) {
        return machineDicomTagRepository.findByMachineId(machineId);
    }

    @PostMapping
    @Transactional
    public List<MachineDicomTag> saveMachineTags(@PathVariable String machineId, @RequestBody List<MachineDicomTag> tags) {
        // Delete existing tags for this machine first
        machineDicomTagRepository.deleteByMachineId(machineId);
        
        // Save new tags
        for (MachineDicomTag tag : tags) {
            tag.setId(null); // Ensure creation
            tag.setMachineId(machineId);
        }
        return machineDicomTagRepository.saveAll(tags);
    }

    @PostMapping("/set-default")
    @Transactional
    public List<MachineDicomTag> setDefaultTags(@PathVariable String machineId) {
        // Delete existing
        machineDicomTagRepository.deleteByMachineId(machineId);

        // Fetch all global DICOM tags
        List<DicomTag> globalTags = dicomTagRepository.findAll();

        // Map to MachineDicomTag
        List<MachineDicomTag> machineTags = globalTags.stream().map(g -> {
            MachineDicomTag mt = new MachineDicomTag();
            mt.setMachineId(machineId);
            mt.setDicomTagId(g.getDicomTagId());
            mt.setVr(g.getVr());
            mt.setComments(g.getComments());
            mt.setDefaultValue(g.getDefaultValue());
            mt.setIsEmpty(g.getEmptyTag());
            mt.setValueSource("Static");
            mt.setActiveForWorklist(false);
            return mt;
        }).collect(Collectors.toList());

        return machineDicomTagRepository.saveAll(machineTags);
    }

    @DeleteMapping
    @Transactional
    public ResponseEntity<?> deleteAllMachineTags(@PathVariable String machineId) {
        machineDicomTagRepository.deleteByMachineId(machineId);
        return ResponseEntity.ok().body("All machine tags deleted.");
    }
}
