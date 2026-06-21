package com.developer.dochubbackend.platform.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api")
class PlatformController {

    @GetMapping("/health")
    PlatformHealthResponse health() {
        return new PlatformHealthResponse("ok", Instant.now());
    }

    @GetMapping("/platform")
    PlatformSummaryResponse platform() {
        return new PlatformSummaryResponse(
                "CollabDoc",
                "0.1.0",
                "Phase 1 architecture foundation",
                List.of("passwordless-auth", "workspaces", "documents", "collaboration", "comments", "notifications", "version-history", "search")
        );
    }
}
