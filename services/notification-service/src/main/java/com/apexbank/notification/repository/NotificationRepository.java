package com.apexbank.notification.repository;
import com.apexbank.notification.model.Notification;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface NotificationRepository extends JpaRepository<Notification,UUID>{
 boolean existsByEventIdAndUserId(UUID eventId,UUID userId);
 List<Notification> findTop100ByUserIdOrderByCreatedAtDesc(UUID userId);
 List<Notification> findTop100ByOrderByCreatedAtDesc();
}
