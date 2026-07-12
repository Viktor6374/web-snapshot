package com.github.viktor6374.websnapshot.snapshot.infrastructure.client;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.resilience.ResilienceAutoConfiguration;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = FetcherRestClientCircuitBreakerIntegrationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
class FetcherRestClientCircuitBreakerIntegrationTest {

    private static final AtomicInteger REQUEST_COUNT = new AtomicInteger();
    private static final HttpServer FETCHER_SERVER;
    private static final int FETCHER_PORT;

    static {
        try {
            FETCHER_SERVER = HttpServer.create(new InetSocketAddress(0), 0);
            FETCHER_PORT = FETCHER_SERVER.getAddress().getPort();
            FETCHER_SERVER.createContext("/api/v1/jobs", exchange -> {
                REQUEST_COUNT.incrementAndGet();
                exchange.sendResponseHeaders(503, -1);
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
        registry.add("resilience4j.retry.instances.fetcher-service.max-attempts", () -> 1);
        registry.add("resilience4j.circuitbreaker.instances.fetcher-service.minimum-number-of-calls", () -> 2);
        registry.add("resilience4j.circuitbreaker.instances.fetcher-service.sliding-window-size", () -> 2);
        registry.add("resilience4j.circuitbreaker.instances.fetcher-service.failure-rate-threshold", () -> 50);
        registry.add("resilience4j.circuitbreaker.instances.fetcher-service.wait-duration-in-open-state", () -> "30s");
        registry.add("resilience4j.timelimiter.instances.fetcher-service.timeout-duration", () -> "5s");
    }

    @AfterAll
    static void stopServer() {
        FETCHER_SERVER.stop(0);
    }

    @Test
    void submitSnapshotJob_opensCircuitBreakerAfterRepeatedFailures() {
        REQUEST_COUNT.set(0);
        ProcessSnapshotJobRequest request = new ProcessSnapshotJobRequest(
                UUID.randomUUID(),
                "https://example.com"
        );

        assertThatThrownBy(() -> fetcherRestClient.submitSnapshotJob(request))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> fetcherRestClient.submitSnapshotJob(request))
                .isInstanceOf(RuntimeException.class);

        int callsBeforeOpenCircuit = REQUEST_COUNT.get();

        assertThatThrownBy(() -> fetcherRestClient.submitSnapshotJob(request))
                .isInstanceOf(CallNotPermittedException.class);

        assertThat(REQUEST_COUNT.get()).isEqualTo(callsBeforeOpenCircuit);
    }
}
