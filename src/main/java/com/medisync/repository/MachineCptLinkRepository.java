package com.medisync.repository;

import com.medisync.model.MachineCptLink;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MachineCptLinkRepository extends JpaRepository<MachineCptLink, Integer> {
    List<MachineCptLink> findByMachineId(String machineId);
    boolean existsByMachineIdAndCptCode(String machineId, String cptCode);
    List<MachineCptLink> findByCptCodeAndStatus(String cptCode, String status);
}
