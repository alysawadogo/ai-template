package com.template.core.config.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/**
 * Configuration for secret management, supporting both local development and production.
 * In production, secrets are read from environment variables that would be set from
 * Google Cloud Secret Manager or similar external secret management systems.
 */
@Configuration
public class SecretManagerConfig {

    private final Environment environment;

    public SecretManagerConfig(Environment environment) {
        this.environment = environment;
    }

    /**
     * Provides a secret resolver implementation based on the active profile.
     */
    @Bean
    public SecretResolver secretResolver() {
        if (isProdProfile()) {
            return new EnvironmentSecretResolver(environment);
        } else {
            return new PropertySecretResolver(environment);
        }
    }
    
    private boolean isProdProfile() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equals(profile) || "production".equals(profile)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Interface for resolving secrets from different sources
     */
    public interface SecretResolver {
        String resolveSecret(String secretName, String defaultValue);
    }

    /**
     * Resolves secrets from environment variables - used in production
     * In a cloud environment, these would be populated from GCP Secret Manager
     */
    @Profile("prod")
    public static class EnvironmentSecretResolver implements SecretResolver {
        private final Environment environment;

        public EnvironmentSecretResolver(Environment environment) {
            this.environment = environment;
        }

        @Override
        public String resolveSecret(String secretName, String defaultValue) {
            // Convert secretName to environment variable format
            // e.g., jwt.secret.key -> JWT_SECRET_KEY
            String envKey = secretName.toUpperCase().replace('.', '_');
            
            // First check standard environment format
            String value = System.getenv(envKey);
            
            if (value == null || value.isEmpty()) {
                // Then check Spring environment format
                value = environment.getProperty(secretName);
            }
            
            return (value != null && !value.isEmpty()) ? value : defaultValue;
        }
    }

    /**
     * Resolves secrets from properties - used in non-production environments
     */
    @Profile("!prod")
    public static class PropertySecretResolver implements SecretResolver {
        private final Environment environment;

        public PropertySecretResolver(Environment environment) {
            this.environment = environment;
        }

        @Override
        public String resolveSecret(String secretName, String defaultValue) {
            String propName = "app.secrets." + secretName;
            String value = environment.getProperty(propName);
            return value != null ? value : defaultValue;
        }
    }
}