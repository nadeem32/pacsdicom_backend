package com.medisync.controller;

import com.medisync.model.DicomSopClass;
import com.medisync.repository.DicomSopClassRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dicom-sop-classes")
@CrossOrigin(origins = "*")
public class DicomSopClassController {

    @Autowired
    private DicomSopClassRepository dicomSopClassRepository;

    @PostConstruct
    public void seedDefaultSopClasses() {
        if (dicomSopClassRepository.count() == 0) {
            saveSop("1.2.840.10008.5.1.4.1.1.2", "CT Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.4", "MR Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.7", "Secondary Capture Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.1", "Computed Radiography Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.6.1", "Ultrasound Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.20", "Nuclear Medicine Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.12.1", "X-Ray Angiographic Image Storage", true);
            saveSop("1.2.840.10008.5.1.4.1.1.12.2", "X-Ray Radiofluoroscopic Image Storage", true);
        }
    }

    private void saveSop(String uid, String name, boolean active) {
        DicomSopClass sc = new DicomSopClass();
        sc.setUid(uid);
        sc.setName(name);
        sc.setActive(active);
        dicomSopClassRepository.save(sc);
    }

    @GetMapping
    public List<DicomSopClass> getAllSopClasses() {
        return dicomSopClassRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createOrUpdateSopClass(@RequestBody DicomSopClass sopClass) {
        if (sopClass.getUid() == null || sopClass.getUid().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("SOP Class UID is required.");
        }
        if (sopClass.getName() == null || sopClass.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("SOP Class Name is required.");
        }
        
        DicomSopClass saved = dicomSopClassRepository.save(sopClass);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{uid}")
    public ResponseEntity<?> deleteSopClass(@PathVariable String uid) {
        if (dicomSopClassRepository.existsById(uid)) {
            dicomSopClassRepository.deleteById(uid);
            return ResponseEntity.ok().body("SOP Class deleted successfully.");
        }
        return ResponseEntity.notFound().build();
    }
}
