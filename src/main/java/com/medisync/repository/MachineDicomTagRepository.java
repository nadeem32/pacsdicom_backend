package com.medisync.repository;

import com.medisync.model.MachineDicomTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MachineDicomTagRepository extends JpaRepository<MachineDicomTag, Integer> {
    List<MachineDicomTag> findByMachineId(String machineId);
    void deleteByMachineId(String machineId);
}
