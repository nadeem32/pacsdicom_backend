package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "machine_schedules")
@Data
public class MachineSchedule {

    @Id
    @Column(name = "machine_id", length = 50)
    private String machineId; // Machine code/id, e.g., 'MC-101'

    @Column(name = "max_per_day", nullable = false)
    private Integer maxPerDay = 10;

    @Column(name = "slot_duration_minutes", nullable = false)
    private Integer slotDurationMinutes = 50;

    @Column(name = "start_time", nullable = false, length = 10)
    private String startTime = "08:00"; // 'HH:mm' format
}
