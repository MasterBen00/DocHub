package com.developer.dochubbackend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
class OpenApiConfig {

    @Bean
    OpenAPI collabDocOpenApi() {
        final String bearer = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("DocHub API")
                        .version("0.1.0")
                        .description("""
                                REST and WebSocket API for DocHub, a real-time collaborative document workspace.

                                **Authentication** — passwordless. Request a magic link, verify it for a short-lived
                                Bearer access token (sent in the `Authorization` header). Web clients receive the
                                refresh token in an httpOnly cookie; native clients (header `X-DocHub-Client: native`)
                                receive it in the response body. Send the access token as `Authorization: Bearer <token>`.

                                **Realtime** — connect to `WS /ws/documents/{id}?access_token=<jwt>`; messages are
                                `yjs:<base64>` (document updates) and `awareness:<base64>` (cursors/presence).
                                """)
                        .contact(new Contact().name("DocHub").email("login@dochub.local"))
                        .license(new License().name("Proprietary")))
                .components(new Components().addSecuritySchemes(bearer, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token from POST /api/auth/magic-link/verify")))
                .addSecurityItem(new SecurityRequirement().addList(bearer))
                .tags(List.of(
                        new Tag().name("Auth").description("Passwordless magic-link authentication and sessions"),
                        new Tag().name("Workspaces").description("Workspaces, members (RBAC), and activity"),
                        new Tag().name("Documents").description("Folders, documents, versions, comments, search, image upload"),
                        new Tag().name("Notifications").description("In-app inbox and native push device registration"),
                        new Tag().name("Users").description("Profile and avatar"),
                        new Tag().name("Files").description("Served avatars and document images")));
    }
}
