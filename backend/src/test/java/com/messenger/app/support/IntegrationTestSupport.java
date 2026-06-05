package com.messenger.app.support;

import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.auth.dto.LoginRequest;
import com.messenger.app.auth.dto.RegisterRequest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Вспомогательные методы для HTTP-интеграционных тестов (регистрация, логин, заголовки JWT).
 */
public final class IntegrationTestSupport {

    private IntegrationTestSupport() {
    }

    public static AuthResponse registerUser(TestRestTemplate restTemplate, String baseUrl, String namePrefix) {
        RegisterRequest request = new RegisterRequest();
        long suffix = System.nanoTime();
        request.setUsername(namePrefix + "_" + suffix);
        request.setEmail(namePrefix + "_" + suffix + "@test.local");
        request.setPassword("password123");
        request.setDisplayName(namePrefix);

        AuthResponse response = restTemplate.postForObject(baseUrl + "/api/auth/register", request, AuthResponse.class);
        assertNotNull(response, "Registration failed for " + namePrefix);
        return response;
    }

    public static AuthResponse loginAdmin(TestRestTemplate restTemplate, String baseUrl) {
        LoginRequest login = new LoginRequest();
        login.setUsername("admin");
        login.setPassword("admin123");

        AuthResponse response = restTemplate.postForObject(baseUrl + "/api/auth/login", login, AuthResponse.class);
        assertNotNull(response, "Admin login failed — check AdminBootstrapService and application-test.yml");
        return response;
    }

    public static HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    public static <T> T body(ResponseEntity<T> response) {
        assertNotNull(response.getBody());
        return response.getBody();
    }
}
