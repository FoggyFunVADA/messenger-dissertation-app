package com.messenger.app.integration;

import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.benchmark.dto.SeedResult;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.support.AbstractIntegrationTest;
import com.messenger.app.support.IntegrationTestSupport;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет полный цикл benchmark seed через REST: генерация → наличие в MongoDB → очистка → удаление.
 */
@DisplayName("Интеграция: очистка benchmark seed (Testcontainers)")
class BenchmarkSeedCleanupIntegrationTest extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("POST seed создаёт benchmark-пользователей, DELETE seed удаляет их из MongoDB")
    void seedAndClear_removesBenchmarkUsersFromMongo() {
        String baseUrl = "http://localhost:" + port;
        AuthResponse admin = IntegrationTestSupport.loginAdmin(restTemplate, baseUrl);

        ResponseEntity<SeedResult> seedResponse = restTemplate.exchange(
                baseUrl + "/api/benchmarks/seed?users=2&chats=1&messagesPerChat=3",
                HttpMethod.POST,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(admin.getToken())),
                SeedResult.class);

        assertEquals(HttpStatus.OK, seedResponse.getStatusCode());
        assertTrue(userRepository.findByUsername("benchmark_user_0").isPresent());
        assertTrue(userRepository.findByUsername("benchmark_user_1").isPresent());

        ResponseEntity<PageResponse<UserDto>> listAfterSeed = restTemplate.exchange(
                baseUrl + "/api/users/admin?query=benchmark_user",
                HttpMethod.GET,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(admin.getToken())),
                new ParameterizedTypeReference<>() {});

        assertEquals(HttpStatus.OK, listAfterSeed.getStatusCode());
        assertTrue(IntegrationTestSupport.body(listAfterSeed).getTotalElements() >= 2);

        ResponseEntity<SeedResult> clearResponse = restTemplate.exchange(
                baseUrl + "/api/benchmarks/seed",
                HttpMethod.DELETE,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(admin.getToken())),
                SeedResult.class);

        assertEquals(HttpStatus.OK, clearResponse.getStatusCode());
        SeedResult cleared = IntegrationTestSupport.body(clearResponse);
        assertTrue(cleared.getUsersDeleted() >= 2);
        assertFalse(userRepository.findByUsername("benchmark_user_0").isPresent());
        assertFalse(userRepository.findByUsername("benchmark_user_1").isPresent());

        ResponseEntity<PageResponse<UserDto>> listAfterClear = restTemplate.exchange(
                baseUrl + "/api/users/admin?query=benchmark_user",
                HttpMethod.GET,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(admin.getToken())),
                new ParameterizedTypeReference<>() {});

        assertEquals(0, IntegrationTestSupport.body(listAfterClear).getTotalElements());
    }
}
