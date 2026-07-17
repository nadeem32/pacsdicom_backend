package com.medisync.controller;

import com.medisync.model.DicomSubTag;
import com.medisync.repository.DicomSubTagRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dicom-sub-tags")
@CrossOrigin(origins = "*")
public class DicomSubTagController {

    @Autowired
    private DicomSubTagRepository dicomSubTagRepository;

    @PostConstruct
    public void seedDefaultSubTags() {
        if (dicomSubTagRepository.count() == 0) {
            // Seed child tags for Scheduled Procedure Step Sequence (00400100)
            saveSubTag("00400100", "00400001", true); // Scheduled Station AE Title
            saveSubTag("00400100", "00400002", true); // Scheduled Procedure Step Start Date
            saveSubTag("00400100", "00400003", true); // Scheduled Procedure Step Start Time
            saveSubTag("00400100", "00400007", true); // Scheduled Procedure Step Description
            saveSubTag("00400100", "00400009", true); // Scheduled Procedure Step ID
            saveSubTag("00400100", "00080060", true); // Modality
            saveSubTag("00400100", "00400010", true); // Scheduled Station Name
            saveSubTag("00400100", "00400011", true); // Scheduled Procedure Step Location
        }
    }

    private void saveSubTag(String parentTagId, String childTagId, boolean active) {
        DicomSubTag st = new DicomSubTag();
        st.setParentTagId(parentTagId);
        st.setChildTagId(childTagId);
        st.setActive(active);
        dicomSubTagRepository.save(st);
    }

    @GetMapping
    public List<DicomSubTag> getAllSubTags() {
        return dicomSubTagRepository.findAll();
    }

    @GetMapping("/parent/{parentTagId}")
    public List<DicomSubTag> getSubTagsByParent(@PathVariable String parentTagId) {
        return dicomSubTagRepository.findByParentTagId(parentTagId);
    }

    @PostMapping
    public ResponseEntity<?> createOrUpdateSubTag(@RequestBody DicomSubTag subTag) {
        if (subTag.getParentTagId() == null || subTag.getParentTagId().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Parent Tag ID is required.");
        }
        if (subTag.getChildTagId() == null || subTag.getChildTagId().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Child Tag ID is required.");
        }

        // If it's a new subtag, check if it already exists
        if (subTag.getId() == null && dicomSubTagRepository.existsByParentTagIdAndChildTagId(subTag.getParentTagId(), subTag.getChildTagId())) {
            return ResponseEntity.badRequest().body("This sub-tag mapping already exists.");
        }

        DicomSubTag saved = dicomSubTagRepository.save(subTag);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSubTag(@PathVariable Integer id) {
        if (dicomSubTagRepository.existsById(id)) {
            dicomSubTagRepository.deleteById(id);
            return ResponseEntity.ok().body("Sub-tag deleted successfully.");
        }
        return ResponseEntity.notFound().build();
    }
}
