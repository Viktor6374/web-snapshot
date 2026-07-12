package com.github.viktor6374.websnapshot.snapshot.infrastructure.client;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.resilience.ResilienceAutoConfiguration;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = FetcherRestClientRetryIntegrationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
class FetcherRestClientRetryIntegrationTest {

    private static final AtomicInteger REQUEST_COUNT = new AtomicInteger();
    private static final HttpServer FETCHER_SERVER;
    private static final int FETCHER_PORT;

    static {
        try {
            FETCHER_SERVER = HttpServer.create(new InetSocketAddress(0), 0);
            FETCHER_PORT = FETCHER_SERVER.getAddress().getPort();
            FETCHER_SERVER.createContext("/api/v1/jobs", exchange -> {
                int attempt = REQUEST_COUNT.incrementAndGet();
                if (attempt < 3) {
                    exchange.sendResponseHeaders(503, -1);
                } else {
                    exchange.sendResponseHeaders(202, -1);
                }
                exchange.close();
            });
            FETCHER_SERVER.start();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to start mock fetcher server", exception);
        }
    }

    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            LiquibaseAutoConfiguration.class
    })
    @Import({FetcherRestClient.class, ResilienceAutoConfiguration.class})
    static class TestConfig {

        @Bean
        RestClient.Builder restClientBuilder() {
            return RestClient.builder();
        }
    }

    @Autowired
    private FetcherRestClient fetcherRestClient;

    @DynamicPropertySource
    static void resilienceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.application.name", () -> "snapshot-service");
        registry.add("app.services.fetcher-url", () -> "http://localhost:" + FETCHER_PORT);
        registry.add("resilience4j.retry.instances.fetcher-service.max-attempts", () -> 3);
        registry.add("resilience4j.retry.instances.fetcher-service.wait-duration", () -> "10ms");
        registry.add("resilience4j.retry.instances.fetcher-service.enable-exponential-backoff", () -> true);
        registry.add("resilience4j.retry.instances.fetcher-service.exponential-backoff-multiplier", () -> 2);
        registry.add("resilience4j.timelimiter.instances.fetcher-service.timeout-duration", () -> "5s");
    }

    @AfterAll
    static void stopServer() {
        FETCHER_SERVER.stop(0);
    }

    @Test
    void submitSnapshotJob_retriesWithExponentialBackoffUntilSuccess() {
        REQUEST_COUNT.set(0);
        ProcessSnapshotJobRequest request = new ProcessSnapshotJobRequest(
                UUID.randomUUID(),
                "https://example.com"
        );

        fetcherRestClient.submitSnapshotJob(request);

        assertThat(REQUEST_COUNT.get()).isEqualTo(3);
    }
}
