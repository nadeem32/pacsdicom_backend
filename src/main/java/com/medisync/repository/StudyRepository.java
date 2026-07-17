package com.medisync.repository;

import com.medisync.model.Study;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudyRepository extends JpaRepository<Study, String> {
    Optional<Study> findByAccession(String accession);
}
