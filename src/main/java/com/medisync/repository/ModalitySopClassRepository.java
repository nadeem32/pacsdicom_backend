package com.medisync.repository;

import com.medisync.model.ModalitySopClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface ModalitySopClassRepository extends JpaRepository<ModalitySopClass, Integer> {
    List<ModalitySopClass> findByModalityCode(String modalityCode);
    
    @Transactional
    void deleteByModalityCode(String modalityCode);
    
    boolean existsByModalityCodeAndSopClassUid(String modalityCode, String sopClassUid);
}
