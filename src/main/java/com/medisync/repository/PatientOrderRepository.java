package com.medisync.repository;

import com.medisync.model.PatientOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PatientOrderRepository extends JpaRepository<PatientOrder, String> {
    boolean existsByAccession(String accession);
    Optional<PatientOrder> findByAccession(String accession);
}
