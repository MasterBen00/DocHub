package com.developer.dochubbackend.auth.infrastructure;

import com.developer.dochubbackend.user.infrastructure.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "login_audit_events")
public class LoginAuditEventEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 320)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(nullable = false, length = 40)
    private String outcome;

    @Column(length = 160)
    private String reason;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public void setEmail(String email) {
        this.email = email;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }
}
