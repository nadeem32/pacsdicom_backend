package com.medisync.repository;

import com.medisync.model.DicomTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface DicomTagRepository extends JpaRepository<DicomTag, Integer> {
    Optional<DicomTag> findByDicomTagId(String dicomTagId);
    boolean existsByDicomTagId(String dicomTagId);
}
