package com.developer.dochubbackend.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Base class for integration tests. Boots the full Spring context against real
 * PostgreSQL and Redis instances managed by Testcontainers (shared, singleton
 * containers reused across every test class for speed).
 */
@SpringBootTest
public abstract class IntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18")
            .withDatabaseName("collabdoc")
            .withUsername("collabdoc")
            .withPassword("collabdoc");

    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:8-alpine")
            .withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("collabdoc.app-url", () -> "http://localhost");
    }

    @Autowired
    protected WebApplicationContext context;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    protected MockMvc mockMvc;

    @BeforeAll
    static void ignore() {
        // containers started in static initializer
    }

    protected MockMvc mvc() {
        if (mockMvc == null) {
            mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        }
        return mockMvc;
    }

    /** A logged-in session: bearer access token plus the refresh cookie. */
    public record Session(String accessToken, Cookie refreshCookie, UUID userId) {
        public Cookie[] cookies() {
            return refreshCookie == null ? new Cookie[0] : new Cookie[] { refreshCookie };
        }
    }

    /** Run the full passwordless flow and return a usable session. */
    protected Session authenticate(String email) throws Exception {
        MvcResult requested = mvc().perform(post("/api/auth/magic-link/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andReturn();
        JsonNode reqBody = objectMapper.readTree(requested.getResponse().getContentAsString());
        String devLink = reqBody.get("devMagicLink").asText();
        String token = devLink.substring(devLink.indexOf("token=") + 6);

        MvcResult verified = mvc().perform(post("/api/auth/magic-link/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andReturn();
        JsonNode body = objectMapper.readTree(verified.getResponse().getContentAsString());
        String accessToken = body.get("accessToken").asText();
        UUID userId = UUID.fromString(body.get("user").get("id").asText());
        Cookie cookie = verified.getResponse().getCookie("dochub_refresh");
        return new Session(accessToken, cookie, userId);
    }

    protected UUID firstWorkspaceId(Session session) throws Exception {
        MvcResult result = mvc().perform(get("/api/workspaces").header("Authorization", bearer(session)))
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("workspaces").get(0).get("id").asText());
    }

    protected String bearer(Session session) {
        return "Bearer " + session.accessToken();
    }
}
