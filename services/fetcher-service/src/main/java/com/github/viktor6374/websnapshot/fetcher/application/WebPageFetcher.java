package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.fetcher.domain.PageFetchException;
import com.github.viktor6374.websnapshot.resilience.ResilienceCallExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class WebPageFetcher {

    private static final String BULKHEAD_INSTANCE = "external-http";

    private final HttpClient httpClient;
    private final Duration readTimeout;
    private final ResilienceCallExecutor resilienceCallExecutor;

    public WebPageFetcher(@Value("${app.http-client.connect-timeout-ms:5000}") int connectTimeoutMs,
                          @Value("${app.http-client.read-timeout-ms:10000}") int readTimeoutMs,
                          ResilienceCallExecutor resilienceCallExecutor) {
        this.readTimeout = Duration.ofMillis(readTimeoutMs);
        this.resilienceCallExecutor = resilienceCallExecutor;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String fetchHtml(String url) {
        return resilienceCallExecutor.executeWithBulkhead(BULKHEAD_INSTANCE, url, () -> fetchHtmlInternal(url));
    }

    private String fetchHtmlInternal(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(readTimeout)
                    .GET()
                    .header("User-Agent", "web-snapshot-fetcher/1.0")
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();

            if (statusCode >= 400) {
                throw new PageFetchException("HTTP error " + statusCode + " while fetching " + url);
            }

            return response.body();
        } catch (PageFetchException exception) {
            throw exception;
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new PageFetchException("Failed to fetch " + url + ": " + exception.getMessage(), exception);
        }
    }
}
