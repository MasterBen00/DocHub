package com.developer.dochubbackend.platform.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformControllerTest {

    private final PlatformController controller = new PlatformController();

    @Test
    void healthReportsOkStatus() {
        PlatformHealthResponse response = controller.health();

        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.checkedAt()).isNotNull();
    }

    @Test
    void platformDescribesCurrentPhase() {
        PlatformSummaryResponse response = controller.platform();

        assertThat(response.product()).isEqualTo("CollabDoc");
        assertThat(response.phase()).isEqualTo("Phase 1 architecture foundation");
        assertThat(response.modules()).contains("passwordless-auth", "documents", "collaboration");
    }
}
