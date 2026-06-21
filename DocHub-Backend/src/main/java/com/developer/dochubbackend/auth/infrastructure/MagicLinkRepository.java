package com.developer.dochubbackend.auth.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MagicLinkRepository extends JpaRepository<MagicLinkEntity, UUID> {
    Optional<MagicLinkEntity> findByTokenHash(String tokenHash);
}
