package com.medisync.repository;

import com.medisync.model.DicomSubTag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DicomSubTagRepository extends JpaRepository<DicomSubTag, Integer> {
    List<DicomSubTag> findByParentTagId(String parentTagId);
    boolean existsByParentTagIdAndChildTagId(String parentTagId, String childTagId);
}
