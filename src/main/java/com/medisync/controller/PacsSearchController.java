package com.medisync.controller;

import com.medisync.model.ImageArchiveManifest;
import com.medisync.model.Patient;
import com.medisync.model.Study;
import com.medisync.repository.ImageArchiveManifestRepository;
import com.medisync.repository.PatientRepository;
import com.medisync.repository.StudyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pacs/search")
@CrossOrigin(origins = "*")
public class PacsSearchController {

    @Autowired
    private ImageArchiveManifestRepository manifestRepository;

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private PatientRepository patientRepository;

    @GetMapping
    public ResponseEntity<?> searchPacs(
            @RequestParam(value = "mrn", required = false) String mrn,
            @RequestParam(value = "accession", required = false) String accession,
            @RequestParam(value = "modality", required = false) String modality
    ) {
        List<ImageArchiveManifest> manifests = manifestRepository.findAll();

        // Join manifests with studies and patients
        List<Map<String, Object>> results = new ArrayList<>();

        for (ImageArchiveManifest manifest : manifests) {
            Study study = studyRepository.findByAccession(manifest.getAccession()).orElse(null);
            if (study == null) continue;

            Patient patient = patientRepository.findByMrn(study.getPatientMrn()).orElse(null);
            
            // Filter criteria
            if (mrn != null && !mrn.isEmpty() && !study.getPatientMrn().equalsIgnoreCase(mrn)) {
                continue;
            }
            if (accession != null && !accession.isEmpty() && !study.getAccession().equalsIgnoreCase(accession)) {
                continue;
            }
            if (modality != null && !modality.isEmpty() && !study.getModality().equalsIgnoreCase(modality)) {
                continue;
            }

            Map<String, Object> match = new HashMap<>();
            match.put("id", manifest.getId());
            match.put("studyInstanceUid", manifest.getStudyInstanceUid());
            match.put("accession", manifest.getAccession());
            match.put("filePath", manifest.getFilePath());
            match.put("fileSizeBytes", manifest.getFileSizeBytes());
            match.put("storageTier", manifest.getStorageTier());
            match.put("createdTime", manifest.getCreatedAt());

            match.put("modality", study.getModality());
            match.put("bodyPart", study.getBodyPart());
            match.put("studyDescription", study.getDescription());
            match.put("studyStatus", study.getStatus());

            if (patient != null) {
                match.put("patientName", patient.getName());
                match.put("patientMrn", patient.getMrn());
                match.put("patientGender", patient.getGender());
                match.put("patientDob", patient.getDob());
            } else {
                match.put("patientName", "Unknown");
                match.put("patientMrn", study.getPatientMrn());
            }

            results.add(match);
        }

        return ResponseEntity.ok(results);
    }
}
