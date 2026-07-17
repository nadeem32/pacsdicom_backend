package com.medisync.service;

import com.medisync.model.NotificationQueue;
import com.medisync.repository.NotificationQueueRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class NotificationDispatcherService {

    @Autowired
    private NotificationQueueRepository notificationQueueRepository;

    @Scheduled(fixedDelay = 60000) // Runs every 60 seconds
    public void dispatchNotifications() {
        List<NotificationQueue> pending = notificationQueueRepository.findByStatus("Pending");
        if (pending.isEmpty()) {
            return;
        }

        System.out.println("Processing " + pending.size() + " pending notifications from queue...");

        for (NotificationQueue notif : pending) {
            try {
                notif.setAttempts(notif.getAttempts() + 1);
                notif.setLastAttempt(OffsetDateTime.now());

                // Simulated Mock Dispatching
                System.out.printf("MOCK DISPATCH [%s] to %s: %s%n", 
                        notif.getChannel(), notif.getRecipientContact(), notif.getMessageBody());

                // Mark as Sent
                notif.setStatus("Sent");
            } catch (Exception e) {
                System.err.println("Failed to dispatch notification ID " + notif.getId() + ": " + e.getMessage());
                notif.setStatus("Failed");
            }
            notificationQueueRepository.save(notif);
        }
    }
}
