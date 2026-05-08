package com.drinkindev.moviedataanalysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminUserIntegrationIT {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private HttpClient httpClient;

    @BeforeEach
    void setUp() {
        httpClient = HttpClient.newHttpClient();
    }

    @Test
    void adminUserManagementAndBehaviorTraceWorks() throws Exception {
        String username = "codex_admin_user_" + System.currentTimeMillis();
        String password = "user123456";

        JsonNode adminLogin = postJson("/api/v1/auth/login", Map.of(
                "account", "seed_admin",
                "password", "admin123456"), null);
        String adminAccessToken = adminLogin.path("data").path("tokenPair").path("accessToken").asText();
        String adminRefreshToken = adminLogin.path("data").path("tokenPair").path("refreshToken").asText();
        assertThat(adminAccessToken).isNotBlank();

        JsonNode refreshed = postJson("/api/v1/auth/refresh", Map.of("refreshToken", adminRefreshToken), null);
        assertThat(refreshed.path("code").asText()).isEqualTo("SUCCESS");

        JsonNode register = postJson("/api/v1/auth/register", Map.of(
                "username", username,
                "password", password,
                "nickname", "Codex联调用户",
                "email", username + "@example.com"), null);
        String userId = register.path("data").path("userId").asText();
        assertThat(userId).isNotBlank();

        JsonNode userLogin = postJson("/api/v1/auth/login", Map.of(
                "account", username,
                "password", password), null);
        String userAccessToken = userLogin.path("data").path("tokenPair").path("accessToken").asText();
        postJson("/api/v1/movies/238/views", Map.of(), userAccessToken);

        JsonNode list = getJson("/api/v1/admin/users?keyword=" + username + "&pageNo=1&pageSize=10", adminAccessToken);
        assertThat(list.toString()).contains(userId);

        JsonNode detail = getJson("/api/v1/admin/users/" + userId, adminAccessToken);
        assertThat(detail.path("data").path("status").asText()).isEqualTo("ACTIVE");

        JsonNode behaviors = getJson(
                "/api/v1/admin/users/" + userId
                        + "/behaviors?behaviorType=VIEW_MOVIE&targetType=MOVIE&pageNo=1&pageSize=10",
                adminAccessToken);
        assertThat(behaviors.toString()).contains("VIEW_MOVIE");

        postJson("/api/v1/admin/users/" + userId + "/disable", Map.of("reason", "api e2e disable"), adminAccessToken);
        JsonNode disabled = getJson("/api/v1/admin/users/" + userId, adminAccessToken);
        assertThat(disabled.path("data").path("status").asText()).isEqualTo("DISABLED");

        postJson("/api/v1/admin/users/" + userId + "/enable", Map.of("reason", "api e2e enable"), adminAccessToken);
        postJson("/api/v1/admin/users/" + userId + "/role", Map.of(
                "targetRole", "ADMIN",
                "reason", "api e2e promote"), adminAccessToken);
        JsonNode promoted = getJson("/api/v1/admin/users/" + userId, adminAccessToken);
        assertThat(promoted.path("data").path("roleCode").asText()).isEqualTo("ADMIN");

        postJson("/api/v1/admin/users/" + userId + "/role", Map.of(
                "targetRole", "USER",
                "reason", "api e2e restore role"), adminAccessToken);
        JsonNode restored = getJson("/api/v1/admin/users/" + userId, adminAccessToken);
        assertThat(restored.path("data").path("status").asText()).isEqualTo("ACTIVE");
        assertThat(restored.path("data").path("roleCode").asText()).isEqualTo("USER");

        Integer auditCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM audit_log
                WHERE target_type = 'USER'
                  AND target_id = ?
                  AND action_type IN ('DISABLE_USER', 'ENABLE_USER', 'CHANGE_USER_ROLE')
                """,
                Integer.class,
                Long.parseLong(userId));
        assertThat(auditCount).isNotNull().isGreaterThanOrEqualTo(4);
    }

    private JsonNode postJson(String path, Object body, String accessToken) throws Exception {
        String requestBody = objectMapper.writeValueAsString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody));
        applyAuth(builder, accessToken);
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isBetween(200, 299);
        return objectMapper.readTree(response.body());
    }

    private JsonNode getJson(String path, String accessToken) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
        applyAuth(builder, accessToken);
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isBetween(200, 299);
        return objectMapper.readTree(response.body());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private void applyAuth(HttpRequest.Builder builder, String accessToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        }
    }
}
