package com.medisync.repository;

import com.medisync.model.MachineSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MachineScheduleRepository extends JpaRepository<MachineSchedule, String> {
}
