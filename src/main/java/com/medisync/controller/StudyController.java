package com.medisync.controller;

import com.medisync.model.Study;
import com.medisync.repository.StudyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/studies")
@CrossOrigin(origins = "*")
public class StudyController {

    @Autowired
    private StudyRepository studyRepository;

    @GetMapping
    public List<Study> getAllStudies() {
        return studyRepository.findAll();
    }

    @GetMapping("/{accession}")
    public ResponseEntity<?> getStudyByAccession(@PathVariable String accession) {
        return studyRepository.findByAccession(accession)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{accession}")
    public ResponseEntity<?> updateStudy(@PathVariable String accession, @RequestBody Study studyDetails) {
        return studyRepository.findByAccession(accession)
                .map(study -> {
                    study.setModality(studyDetails.getModality());
                    study.setBodyPart(studyDetails.getBodyPart());
                    study.setDescription(studyDetails.getDescription());
                    study.setStatus(studyDetails.getStatus());
                    if (studyDetails.getStudyDate() != null) {
                        study.setStudyDate(studyDetails.getStudyDate());
                    } else if ("In Progress".equals(studyDetails.getStatus()) || "Completed".equals(studyDetails.getStatus())) {
                        study.setStudyDate(java.time.LocalDate.now());
                    }
                    return ResponseEntity.ok(studyRepository.save(study));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
