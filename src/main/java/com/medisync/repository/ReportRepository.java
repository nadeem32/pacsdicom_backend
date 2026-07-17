package com.medisync.repository;

import com.medisync.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, String> {
    Optional<Report> findByAccession(String accession);
    java.util.List<Report> findByFindingsContainingIgnoreCaseOrImpressionContainingIgnoreCaseOrClinicalHistoryContainingIgnoreCase(
            String findings, String impression, String clinicalHistory
    );
}
