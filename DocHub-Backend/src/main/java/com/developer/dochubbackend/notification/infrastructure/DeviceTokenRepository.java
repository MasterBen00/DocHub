package com.developer.dochubbackend.notification.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository extends JpaRepository<DeviceTokenEntity, UUID> {
    List<DeviceTokenEntity> findByUser_Id(UUID userId);

    Optional<DeviceTokenEntity> findByToken(String token);
}
