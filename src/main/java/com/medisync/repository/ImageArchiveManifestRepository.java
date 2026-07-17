package com.medisync.repository;

import com.medisync.model.ImageArchiveManifest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImageArchiveManifestRepository extends JpaRepository<ImageArchiveManifest, Integer> {
    List<ImageArchiveManifest> findByStudyInstanceUid(String studyInstanceUid);
    List<ImageArchiveManifest> findByAccession(String accession);
}
