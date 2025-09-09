package com.template.core.exception;

import lombok.Getter;

@Getter
public class RateLimitExceededException extends RuntimeException {
    
    private final String endpoint;
    private final Long retryAfter;

    public RateLimitExceededException(String message) {
        super(message);
        this.endpoint = null;
        this.retryAfter = null;
    }

    public RateLimitExceededException(String endpoint, Long retryAfter) {
        super(String.format("Rate limit exceeded for endpoint: %s. Retry after %d seconds", endpoint, retryAfter));
        this.endpoint = endpoint;
        this.retryAfter = retryAfter;
    }

    public RateLimitExceededException(String message, String endpoint, Long retryAfter) {
        super(message);
        this.endpoint = endpoint;
        this.retryAfter = retryAfter;
    }
}