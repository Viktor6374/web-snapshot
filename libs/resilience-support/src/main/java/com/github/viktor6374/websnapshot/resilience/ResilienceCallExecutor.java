package com.github.viktor6374.websnapshot.resilience;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

@Component
public class ResilienceCallExecutor {

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;
    private final TimeLimiterRegistry timeLimiterRegistry;
    private final BulkheadRegistry bulkheadRegistry;
    private final ScheduledExecutorService timeLimiterScheduler;
    private final ResilienceFailureLogger failureLogger;

    public ResilienceCallExecutor(CircuitBreakerRegistry circuitBreakerRegistry,
                                  RetryRegistry retryRegistry,
                                  TimeLimiterRegistry timeLimiterRegistry,
                                  BulkheadRegistry bulkheadRegistry,
                                  ScheduledExecutorService resilienceTimeLimiterScheduler,
                                  ResilienceFailureLogger failureLogger) {
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.retryRegistry = retryRegistry;
        this.timeLimiterRegistry = timeLimiterRegistry;
        this.bulkheadRegistry = bulkheadRegistry;
        this.timeLimiterScheduler = resilienceTimeLimiterScheduler;
        this.failureLogger = failureLogger;
    }

    public <T> T executeRemote(String instanceName, String url, Supplier<T> supplier) {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(instanceName);
        Retry retry = retryRegistry.retry(instanceName);
        TimeLimiter timeLimiter = timeLimiterRegistry.timeLimiter(instanceName);
        AtomicInteger attempts = new AtomicInteger(1);

        retry.getEventPublisher().onRetry(event -> attempts.set(event.getNumberOfRetryAttempts() + 1));

        Supplier<T> decoratedSupplier = CircuitBreaker.decorateSupplier(
                circuitBreaker,
                Retry.decorateSupplier(retry, supplier)
        );

        Supplier<CompletableFuture<T>> futureSupplier = () -> CompletableFuture.supplyAsync(
                decoratedSupplier,
                timeLimiterScheduler
        );

        try {
            return TimeLimiter.decorateCompletionStage(
                    timeLimiter,
                    timeLimiterScheduler,
                    futureSupplier
            ).get().toCompletableFuture().get();
        } catch (ExecutionException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            Throwable cause = unwrap(exception);
            failureLogger.logFailure(url, attempts.get(), cause);
            return rethrow(cause);
        }
    }

    public void executeRemoteVoid(String instanceName, String url, Runnable runnable) {
        executeRemote(instanceName, url, () -> {
            runnable.run();
            return null;
        });
    }

    public <T> T executeWithBulkhead(String instanceName, String url, Supplier<T> supplier) {
        Bulkhead bulkhead = bulkheadRegistry.bulkhead(instanceName);
        try {
            return Bulkhead.decorateSupplier(bulkhead, supplier).get();
        } catch (Exception exception) {
            failureLogger.logFailure(url, 1, exception);
            throw exception;
        }
    }

    private Throwable unwrap(Throwable throwable) {
        if (throwable instanceof ExecutionException || throwable instanceof CompletionException) {
            Throwable cause = throwable.getCause();
            return cause != null ? cause : throwable;
        }
        return throwable;
    }

    private <T> T rethrow(Throwable throwable) {
        if (throwable instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }
        if (throwable instanceof Error error) {
            throw error;
        }
        if (throwable instanceof CallNotPermittedException callNotPermittedException) {
            throw callNotPermittedException;
        }
        throw new RuntimeException(throwable);
    }
}
