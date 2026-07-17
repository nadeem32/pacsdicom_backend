package com.medisync.repository;

import com.medisync.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByMrn(String mrn);
    boolean existsByMrn(String mrn);
    void deleteByMrn(String mrn);
}
