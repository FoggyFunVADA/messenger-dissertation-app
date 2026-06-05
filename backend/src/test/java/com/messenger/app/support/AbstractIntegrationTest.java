package com.messenger.app.support;

import com.messenger.app.search.repository.SearchDocumentRepository;
import com.messenger.app.search.service.MessageIndexService;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Базовый класс интеграционных тестов.
 * <ul>
 *   <li>MongoDB и PostgreSQL — один общий контейнер на JVM (Testcontainers, нужен Docker)</li>
 *   <li>Elasticsearch, Redis — отключены/замоканы (см. {@code application-test.yml})</li>
 *   <li>{@link MessageIndexService} — mock, чтобы не требовать ES при seed/сообщениях</li>
 * </ul>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("messenger_test")
            .withUsername("test")
            .withPassword("test");

    static {
        MONGO.start();
        POSTGRES.start();
    }

    @MockBean
    protected ElasticsearchOperations elasticsearchOperations;

    @MockBean
    protected SearchDocumentRepository searchDocumentRepository;

    @MockBean
    protected MessageIndexService messageIndexService;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", MONGO::getReplicaSetUrl);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
