package com.medisync.controller;

import com.medisync.model.DicomTag;
import com.medisync.repository.DicomTagRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dicom-tags")
@CrossOrigin(origins = "*")
public class DicomTagController {

    @Autowired
    private DicomTagRepository dicomTagRepository;

    @PostConstruct
    public void seedDefaultTags() {
        if (dicomTagRepository.count() == 0) {
            saveTag("00080005", "CS", "ISO_IR 100", "Specific Character Set", true, false);
            saveTag("00080050", "SH", "", "Accession Number", true, false);
            saveTag("00080090", "PN", "", "Referring Physicians Name", true, false);
            saveTag("00081110", "SQ", "", "Referenced Study Sequence", true, true);
            saveTag("00081120", "SQ", "", "Referenced Patient Sequence", true, true);
            saveTag("00104000", "LT", "", "Patient Comments", true, false);
            saveTag("00100010", "PN", "", "Patients Name", true, false);
            saveTag("00100020", "LO", "", "Patient ID", true, false);
            saveTag("00100030", "DA", "", "Patients Birth Date", true, false);
            saveTag("00101010", "AS", "", "Patients Age", true, false);
            
            // MWL Sequence and Child Tags Seeding
            saveTag("00400100", "SQ", "", "Scheduled Procedure Step Sequence", true, true);
            saveTag("00400001", "AE", "", "Scheduled Station AE Title", true, false);
            saveTag("00400002", "DA", "", "Scheduled Procedure Step Start Date", true, false);
            saveTag("00400003", "TM", "", "Scheduled Procedure Step Start Time", true, false);
            saveTag("00400007", "LO", "", "Scheduled Procedure Step Description", true, false);
            saveTag("00400009", "SH", "", "Scheduled Procedure Step ID", true, false);
            saveTag("00080060", "CS", "", "Modality", true, false);
            saveTag("00400010", "SH", "", "Scheduled Station Name", true, false);
            saveTag("00400011", "SH", "", "Scheduled Procedure Step Location", true, false);
        }
    }

    private void saveTag(String tagId, String vr, String defVal, String comments, boolean active, boolean empty) {
        DicomTag t = new DicomTag();
        t.setDicomTagId(tagId);
        t.setVr(vr);
        t.setDefaultValue(defVal);
        t.setComments(comments);
        t.setActive(active);
        t.setEmptyTag(empty);
        dicomTagRepository.save(t);
    }

    @GetMapping
    public List<DicomTag> getAllTags() {
        return dicomTagRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createOrUpdateTag(@RequestBody DicomTag tag) {
        if (tag.getDicomTagId() == null || tag.getDicomTagId().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("DICOM Tag ID is required.");
        }
        
        // If it's a new tag, check if it already exists
        if (tag.getId() == null && dicomTagRepository.existsByDicomTagId(tag.getDicomTagId())) {
            return ResponseEntity.badRequest().body("DICOM Tag ID already exists.");
        }

        DicomTag saved = dicomTagRepository.save(tag);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTag(@PathVariable Integer id) {
        if (dicomTagRepository.existsById(id)) {
            dicomTagRepository.deleteById(id);
            return ResponseEntity.ok().body("Tag deleted successfully.");
        }
        return ResponseEntity.notFound().build();
    }
}
