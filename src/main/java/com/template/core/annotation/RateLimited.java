package com.template.core.annotation;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimited {
    
    /**
     * Maximum number of requests allowed
     */
    int value() default 100;
    
    /**
     * Time window for the rate limit
     */
    int window() default 1;
    
    /**
     * Time unit for the window
     */
    TimeUnit timeUnit() default TimeUnit.MINUTES;
    
    /**
     * Rate limit key (can use SpEL expressions)
     * Default uses IP address
     */
    String key() default "";
    
    /**
     * Whether to apply rate limit per user or globally
     */
    boolean perUser() default true;
    
    /**
     * Custom error message
     */
    String message() default "Rate limit exceeded";
}