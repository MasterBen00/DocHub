package com.developer.dochubbackend;

import com.developer.dochubbackend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentLifecycleIntegrationTest extends IntegrationTest {

    private String email() {
        return "doc-" + UUID.randomUUID() + "@dochub.test";
    }

    private UUID createDocument(Session session, UUID workspaceId, String title, String content) throws Exception {
        MvcResult result = mvc().perform(post("/api/workspaces/" + workspaceId + "/documents")
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"content\":\"" + content + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("id").asText());
    }

    @Test
    void fullDocumentLifecycle() throws Exception {
        Session session = authenticate(email());
        UUID workspaceId = firstWorkspaceId(session);

        UUID docId = createDocument(session, workspaceId, "Roadmap", "initial body");

        // Read
        mvc().perform(get("/api/documents/" + docId).header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Roadmap"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Update
        mvc().perform(put("/api/documents/" + docId)
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Roadmap v2\",\"content\":\"updated body\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Roadmap v2"));

        // Archive then restore
        mvc().perform(post("/api/documents/" + docId + "/archive").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));
        mvc().perform(post("/api/documents/" + docId + "/restore").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Duplicate
        mvc().perform(post("/api/documents/" + docId + "/duplicate").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Roadmap v2 Copy"));

        // Favorite toggles on, then off
        mvc().perform(post("/api/documents/" + docId + "/favorite").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));
        mvc().perform(post("/api/documents/" + docId + "/favorite").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(false));

        // List should now contain at least the original + the duplicate
        mvc().perform(get("/api/workspaces/" + workspaceId + "/documents").header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void searchFindsDocumentsByContent() throws Exception {
        Session session = authenticate(email());
        UUID workspaceId = firstWorkspaceId(session);
        createDocument(session, workspaceId, "Meeting notes", "discuss the quarterly zephyr launch plan");

        mvc().perform(get("/api/workspaces/" + workspaceId + "/search").param("q", "zephyr")
                        .header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void versionsAreSnapshottedAndRestorable() throws Exception {
        Session session = authenticate(email());
        UUID workspaceId = firstWorkspaceId(session);
        UUID docId = createDocument(session, workspaceId, "Spec", "v1 content");

        mvc().perform(put("/api/documents/" + docId)
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spec\",\"content\":\"v2 content\"}"))
                .andExpect(status().isOk());

        MvcResult versions = mvc().perform(get("/api/documents/" + docId + "/versions")
                        .header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versions.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andReturn();
        JsonNode body = objectMapper.readTree(versions.getResponse().getContentAsString());
        String oldestVersionId = body.get("versions").get(body.get("versions").size() - 1).get("id").asText();

        mvc().perform(post("/api/documents/" + docId + "/versions/" + oldestVersionId + "/restore")
                        .header("Authorization", bearer(session)))
                .andExpect(status().isOk());
    }
}
