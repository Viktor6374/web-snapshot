package com.github.viktor6374.websnapshot.fetcher.domain;

public class PageFetchException extends RuntimeException {

    public PageFetchException(String message) {
        super(message);
    }

    public PageFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
