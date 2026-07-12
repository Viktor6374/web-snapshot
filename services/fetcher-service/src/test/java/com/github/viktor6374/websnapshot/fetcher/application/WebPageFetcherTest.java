package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.fetcher.domain.PageFetchException;
import com.github.viktor6374.websnapshot.resilience.ResilienceCallExecutor;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class WebPageFetcherTest {

    private HttpServer httpServer;
    private int port;
    private WebPageFetcher webPageFetcher;

    @Mock
    private ResilienceCallExecutor resilienceCallExecutor;

    @BeforeEach
    void setUp() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(0), 0);
        port = httpServer.getAddress().getPort();
        lenient().when(resilienceCallExecutor.executeWithBulkhead(any(), any(), any()))
                .thenAnswer(invocation -> {
                    Supplier<?> supplier = invocation.getArgument(2);
                    return supplier.get();
                });
        webPageFetcher = new WebPageFetcher(2000, 2000, resilienceCallExecutor);
    }

    @AfterEach
    void tearDown() {
        if (httpServer != null) {
            httpServer.stop(0);
        }
    }

    @Test
    void fetchHtml_returnsBodyOnSuccess() {
        httpServer.createContext("/page", exchange -> {
            byte[] body = "<html>hello</html>".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        httpServer.start();

        String html = webPageFetcher.fetchHtml("http://localhost:" + port + "/page");

        assertThat(html).isEqualTo("<html>hello</html>");
    }

    @Test
    void fetchHtml_throwsOnHttpError() {
        httpServer.createContext("/missing", exchange -> {
            byte[] body = "not found".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        httpServer.start();

        assertThatThrownBy(() -> webPageFetcher.fetchHtml("http://localhost:" + port + "/missing"))
                .isInstanceOf(PageFetchException.class)
                .hasMessageContaining("HTTP error 404");
    }

    @Test
    void fetchHtml_followsRedirect() {
        httpServer.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://localhost:" + port + "/target");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        httpServer.createContext("/target", exchange -> {
            byte[] body = "<html>redirected</html>".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        httpServer.start();

        String html = webPageFetcher.fetchHtml("http://localhost:" + port + "/redirect");

        assertThat(html).isEqualTo("<html>redirected</html>");
    }
}
