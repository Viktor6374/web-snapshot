package com.github.viktor6374.websnapshot.fetcher.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class ThreadPoolConfig {

    @Bean
    public ThreadPoolExecutor snapshotJobExecutor(
            @Value("${app.executor.core-pool-size:2}") int corePoolSize,
            @Value("${app.executor.max-pool-size:4}") int maxPoolSize,
            @Value("${app.executor.queue-capacity:100}") int queueCapacity,
            @Value("${app.executor.keep-alive-seconds:60}") long keepAliveSeconds) {
        return new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                keepAliveSeconds,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new ThreadPoolExecutor.AbortPolicy()
        );
    }
}
