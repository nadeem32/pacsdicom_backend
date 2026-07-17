package com.medisync.controller;

import com.medisync.model.ModalitySopClass;
import com.medisync.repository.ModalitySopClassRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/modality-sop-classes")
@CrossOrigin(origins = "*")
public class ModalitySopClassController {

    @Autowired
    private ModalitySopClassRepository modalitySopClassRepository;

    @GetMapping("/modality/{modalityCode}")
    public List<ModalitySopClass> getSopClassesByModality(@PathVariable String modalityCode) {
        return modalitySopClassRepository.findByModalityCode(modalityCode);
    }

    @PostMapping("/modality/{modalityCode}")
    public ResponseEntity<?> saveModalitySopClasses(@PathVariable String modalityCode, @RequestBody List<String> sopClassUids) {
        if (modalityCode == null || modalityCode.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Modality code is required.");
        }

        // Delete existing mappings
        modalitySopClassRepository.deleteByModalityCode(modalityCode);

        // Save new mappings
        if (sopClassUids != null && !sopClassUids.isEmpty()) {
            List<ModalitySopClass> mappings = sopClassUids.stream().map(uid -> {
                ModalitySopClass m = new ModalitySopClass();
                m.setModalityCode(modalityCode);
                m.setSopClassUid(uid);
                return m;
            }).collect(Collectors.toList());
            modalitySopClassRepository.saveAll(mappings);
        }

        return ResponseEntity.ok().body("Modality SOP Classes saved successfully.");
    }
}
