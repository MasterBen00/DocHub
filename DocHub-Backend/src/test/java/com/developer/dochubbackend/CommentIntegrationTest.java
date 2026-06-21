package com.developer.dochubbackend;

import com.developer.dochubbackend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CommentIntegrationTest extends IntegrationTest {

    @Test
    void createReplyResolveAndListComments() throws Exception {
        Session session = authenticate("comment-" + UUID.randomUUID() + "@dochub.test");
        UUID workspaceId = firstWorkspaceId(session);

        MvcResult docResult = mvc().perform(post("/api/workspaces/" + workspaceId + "/documents")
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Discussion\",\"content\":\"\"}"))
                .andExpect(status().isOk())
                .andReturn();
        UUID docId = UUID.fromString(objectMapper.readTree(docResult.getResponse().getContentAsString()).get("id").asText());

        // Root comment
        MvcResult rootResult = mvc().perform(post("/api/documents/" + docId + "/comments")
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"First!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        UUID rootId = UUID.fromString(objectMapper.readTree(rootResult.getResponse().getContentAsString()).get("id").asText());

        // Reply
        mvc().perform(post("/api/documents/" + docId + "/comments")
                        .header("Authorization", bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"A reply\",\"parentCommentId\":\"" + rootId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentCommentId").value(rootId.toString()));

        // Resolve root
        mvc().perform(post("/api/documents/" + docId + "/comments/" + rootId + "/resolve")
                        .header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // List shows both
        MvcResult list = mvc().perform(get("/api/documents/" + docId + "/comments")
                        .header("Authorization", bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments.length()").value(2))
                .andReturn();
        JsonNode comments = objectMapper.readTree(list.getResponse().getContentAsString()).get("comments");
        boolean hasReply = false;
        for (JsonNode c : comments) {
            if (rootId.toString().equals(c.path("parentCommentId").asText())) hasReply = true;
        }
        org.assertj.core.api.Assertions.assertThat(hasReply).isTrue();
    }
}
