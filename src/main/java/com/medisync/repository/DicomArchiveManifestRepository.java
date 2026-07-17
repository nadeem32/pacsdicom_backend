package com.medisync.repository;

import com.medisync.model.DicomArchiveManifest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DicomArchiveManifestRepository extends JpaRepository<DicomArchiveManifest, Long> {
    List<DicomArchiveManifest> findByAccession(String accession);
}
