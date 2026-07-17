package com.medisync.repository;

import com.medisync.model.MachineModality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MachineModalityRepository extends JpaRepository<MachineModality, Integer> {
    List<MachineModality> findByMachineId(String machineId);
    void deleteByMachineId(String machineId);
}
