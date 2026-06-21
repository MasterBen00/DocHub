package com.developer.dochubbackend;

import com.developer.dochubbackend.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndRbacIntegrationTest extends IntegrationTest {

    private String email() {
        return "auth-" + UUID.randomUUID() + "@dochub.test";
    }

    @Test
    void magicLinkFlowIssuesTokenAndHttpOnlyRefreshCookie() throws Exception {
        Session session = authenticate(email());
        assertThat(session.accessToken()).isNotBlank();
        assertThat(session.refreshCookie()).isNotNull();
        assertThat(session.refreshCookie().isHttpOnly()).isTrue();
        assertThat(session.refreshCookie().getValue()).isNotBlank();
    }

    @Test
    void authenticatedUserCanListSessions() throws Exception {
        Session session = authenticate(email());
        mvc().perform(get("/api/auth/sessions").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessions").isArray())
                .andExpect(jsonPath("$.sessions.length()").value(1));
    }

    @Test
    void protectedEndpointRejectsMissingToken() throws Exception {
        mvc().perform(get("/api/workspaces"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRequiresCsrfHeaderButSucceedsWithIt() throws Exception {
        Session session = authenticate(email());

        // Without the custom header → blocked (CSRF defense).
        mvc().perform(post("/api/auth/refresh").cookie(session.cookies()))
                .andExpect(status().isForbidden());

        // With the header → new access token issued.
        mvc().perform(post("/api/auth/refresh").cookie(session.cookies()).header("X-DocHub-Request", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void verificationCreatesPersonalWorkspaceOwnedByUser() throws Exception {
        Session session = authenticate(email());
        mvc().perform(get("/api/workspaces").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaces.length()").value(1))
                .andExpect(jsonPath("$.workspaces[0].role").value("OWNER"));
    }

    @Test
    void viewerCannotCreateDocumentsInAnotherUsersWorkspace() throws Exception {
        Session owner = authenticate(email());
        UUID workspaceId = firstWorkspaceId(owner);
        String viewerEmail = email();

        // Owner invites the viewer with VIEWER role.
        mvc().perform(post("/api/workspaces/" + workspaceId + "/members")
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + viewerEmail + "\",\"role\":\"VIEWER\"}"))
                .andExpect(status().isOk());

        Session viewer = authenticate(viewerEmail);
        mvc().perform(post("/api/workspaces/" + workspaceId + "/documents")
                        .header("Authorization", bearer(viewer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Nope\",\"content\":\"\"}"))
                .andExpect(status().isForbidden());
    }
}
