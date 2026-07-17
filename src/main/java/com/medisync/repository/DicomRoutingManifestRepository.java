package com.medisync.repository;

import com.medisync.model.DicomRoutingManifest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DicomRoutingManifestRepository extends JpaRepository<DicomRoutingManifest, String> {
}
