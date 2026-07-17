package com.medisync.repository;

import com.medisync.model.MachineTagProcessing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MachineTagProcessingRepository extends JpaRepository<MachineTagProcessing, Integer> {
    List<MachineTagProcessing> findByMachineId(String machineId);
    void deleteByMachineId(String machineId);
}
