package com.messenger.app.integration;

import com.messenger.app.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Регрессия: эндпоинт {@code GET /api/users/admin} зарегистрирован в Spring MVC (не отдаётся как static resource).
 */
@DisplayName("Интеграция: маршрут админского списка пользователей")
class AdminUsersMappingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void adminUsersEndpoint_isRegistered_notStaticResource() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/users/admin", String.class);

        assertNotEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(
                response.getStatusCode() == HttpStatus.UNAUTHORIZED
                        || response.getStatusCode() == HttpStatus.FORBIDDEN
                        || response.getStatusCode() == HttpStatus.OK,
                "Unexpected status: " + response.getStatusCode());
        if (response.getBody() != null) {
            assertTrue(
                    !response.getBody().contains("No static resource"),
                    "Handler missing, got: " + response.getBody());
        }
    }
}
