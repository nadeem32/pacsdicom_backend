package com.medisync.repository;

import com.medisync.model.Modality;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModalityRepository extends JpaRepository<Modality, String> {
}
