package com.medisync.repository;

import com.medisync.model.NotificationQueue;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationQueueRepository extends JpaRepository<NotificationQueue, Integer> {
    List<NotificationQueue> findByStatus(String status);
}
