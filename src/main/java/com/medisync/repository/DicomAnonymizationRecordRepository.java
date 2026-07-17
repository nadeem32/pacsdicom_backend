package com.medisync.repository;

import com.medisync.model.DicomAnonymizationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DicomAnonymizationRecordRepository extends JpaRepository<DicomAnonymizationRecord, Long> {
    List<DicomAnonymizationRecord> findByDiseaseKeywordContainingIgnoreCase(String keyword);
}
