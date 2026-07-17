package com.medisync.repository;

import com.medisync.model.DicomSopClass;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DicomSopClassRepository extends JpaRepository<DicomSopClass, String> {
}
