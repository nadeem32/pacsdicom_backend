package com.medisync.controller;

import com.medisync.model.DicomRoutingManifest;
import com.medisync.repository.DicomRoutingManifestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routing-manifests")
@CrossOrigin(origins = "*")
public class DicomRoutingManifestController {

    @Autowired
    private DicomRoutingManifestRepository manifestRepository;

    @GetMapping
    public List<DicomRoutingManifest> getAllRoutingManifests() {
        return manifestRepository.findAll();
    }
}
