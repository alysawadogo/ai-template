package com.template.core.config.security;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;

@Slf4j
@Service
public class SupabaseService {

    private final WebClient webClient;
    private final String supabaseUrl;
    private final String supabaseAnonKey;

    public SupabaseService(WebClient.Builder webClientBuilder,
                          @Value("${supabase.auth.url:http://localhost:54321}") String supabaseUrl,
                          @Value("${supabase.auth.key:}") String supabaseAnonKey) {
        this.supabaseUrl = supabaseUrl;
        this.supabaseAnonKey = supabaseAnonKey;
        this.webClient = webClientBuilder
            .baseUrl(supabaseUrl)
            .defaultHeader("apikey", supabaseAnonKey)
            .build();
        
        log.info("SupabaseService initialized with URL: {}", supabaseUrl);
    }

    /**
     * Validates a Supabase JWT token and returns user details
     */
    @RateLimiter(name = "supabase")
    public Mono<UserDetails> validateToken(String token) {
        return webClient.get()
            .uri("/auth/v1/user")
            .header("Authorization", "Bearer " + token)
            .retrieve()
            .bodyToMono(SupabaseUser.class)
            .map(supabaseUser -> User.builder()
                .username(supabaseUser.getEmail())
                .password("")
                .authorities(Collections.emptyList())
                .build())
            .doOnSuccess(user -> log.debug("Successfully validated token for user: {}", user.getUsername()))
            .doOnError(error -> log.warn("Token validation failed: {}", error.getMessage()))
            .onErrorResume(e -> Mono.empty());
    }

    /**
     * Extracts user information from a Supabase JWT token
     */
    @RateLimiter(name = "supabase")
    public Mono<SupabaseUser> getUserInfo(String token) {
        return webClient.get()
            .uri("/auth/v1/user")
            .header("Authorization", "Bearer " + token)
            .retrieve()
            .bodyToMono(SupabaseUser.class)
            .doOnSuccess(user -> log.debug("Retrieved user info for: {}", user.getEmail()))
            .doOnError(error -> log.warn("Failed to get user info: {}", error.getMessage()))
            .onErrorResume(e -> Mono.empty());
    }

    /**
     * Represents a Supabase user from the API response
     */
    public static class SupabaseUser {
        private String id;
        private String email;
        private String phone;
        private String role;
        
        public String getId() {
            return id;
        }
        
        public void setId(String id) {
            this.id = id;
        }
        
        public String getEmail() {
            return email;
        }
        
        public void setEmail(String email) {
            this.email = email;
        }
        
        public String getPhone() {
            return phone;
        }
        
        public void setPhone(String phone) {
            this.phone = phone;
        }
        
        public String getRole() {
            return role;
        }
        
        public void setRole(String role) {
            this.role = role;
        }
    }
}