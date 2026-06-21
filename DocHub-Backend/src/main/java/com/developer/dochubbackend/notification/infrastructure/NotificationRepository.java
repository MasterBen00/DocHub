package com.developer.dochubbackend.notification.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {
    List<NotificationEntity> findTop50ByRecipient_IdOrderByCreatedAtDesc(UUID recipientId);
}
