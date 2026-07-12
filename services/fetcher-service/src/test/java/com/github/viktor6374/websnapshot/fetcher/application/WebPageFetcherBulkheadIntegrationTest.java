package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.resilience.ResilienceAutoConfiguration;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = WebPageFetcherBulkheadIntegrationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
class WebPageFetcherBulkheadIntegrationTest {

    private static final HttpServer PAGE_SERVER;
    private static final int PAGE_PORT;

    static {
        try {
            PAGE_SERVER = HttpServer.create(new InetSocketAddress(0), 0);
            PAGE_PORT = PAGE_SERVER.getAddress().getPort();
            PAGE_SERVER.createContext("/slow", exchange -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(500);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                byte[] body = "<html>slow</html>".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            PAGE_SERVER.start();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to start mock page server", exception);
        }
    }

    @Configuration
    @EnableAutoConfiguration
    @Import({WebPageFetcher.class, ResilienceAutoConfiguration.class})
    static class TestConfig {
    }

    @Autowired
    private WebPageFetcher webPageFetcher;

    @DynamicPropertySource
    static void bulkheadProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.application.name", () -> "fetcher-service");
        registry.add("app.http-client.connect-timeout-ms", () -> 2000);
        registry.add("app.http-client.read-timeout-ms", () -> 5000);
        registry.add("resilience4j.bulkhead.instances.external-http.max-concurrent-calls", () -> 1);
        registry.add("resilience4j.bulkhead.instances.external-http.max-wait-duration", () -> "0ms");
    }

    @AfterAll
    static void stopServer() {
        PAGE_SERVER.stop(0);
    }

    @Test
    void fetchHtml_rejectsConcurrentCallsWhenBulkheadIsFull() throws Exception {
        String url = "http://localhost:" + PAGE_PORT + "/slow";

        CompletableFuture<String> firstCall = CompletableFuture.supplyAsync(() -> webPageFetcher.fetchHtml(url));
        TimeUnit.MILLISECONDS.sleep(50);

        assertThatThrownBy(() -> webPageFetcher.fetchHtml(url))
                .isInstanceOf(BulkheadFullException.class);

        assertThat(firstCall.get(5, TimeUnit.SECONDS)).isEqualTo("<html>slow</html>");
    }
}
