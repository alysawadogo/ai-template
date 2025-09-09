package com.template.core.service.ai;

import com.template.core.config.LangChain4jConfig;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Service for managing chat memory with optional Redis persistence
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "langchain4j", name = "enabled", havingValue = "true", matchIfMissing = false)
public class ChatMemoryService {

    private final LangChain4jConfig.ChatMemoryProvider memoryProvider;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String MEMORY_KEY_PREFIX = "chat:memory:";
    private static final Duration MEMORY_TTL = Duration.ofHours(24);

    /**
     * Get chat memory for a session
     */
    public ChatMemory getChatMemory(String sessionId) {
        return memoryProvider.getChatMemory(sessionId);
    }

    /**
     * Add user message to memory
     */
    public void addUserMessage(String sessionId, String message) {
        ChatMemory memory = getChatMemory(sessionId);
        memory.add(UserMessage.from(message));
        
        // Optionally persist to Redis
        persistMemoryToRedis(sessionId, memory);
        
        log.debug("Added user message to session {}: {}", sessionId, message);
    }

    /**
     * Add AI response to memory
     */
    public void addAiMessage(String sessionId, String message) {
        ChatMemory memory = getChatMemory(sessionId);
        memory.add(AiMessage.from(message));
        
        // Optionally persist to Redis
        persistMemoryToRedis(sessionId, memory);
        
        log.debug("Added AI message to session {}: {}", sessionId, message);
    }

    /**
     * Get conversation history
     */
    public List<ChatMessage> getConversationHistory(String sessionId) {
        ChatMemory memory = getChatMemory(sessionId);
        return memory.messages();
    }

    /**
     * Clear memory for a session
     */
    public void clearMemory(String sessionId) {
        memoryProvider.clearMemory(sessionId);
        
        // Clear from Redis
        String redisKey = MEMORY_KEY_PREFIX + sessionId;
        redisTemplate.delete(redisKey);
        
        log.info("Cleared memory for session: {}", sessionId);
    }

    /**
     * Clear all memories
     */
    public void clearAllMemories() {
        memoryProvider.clearAllMemories();
        
        // Clear from Redis
        String pattern = MEMORY_KEY_PREFIX + "*";
        redisTemplate.delete(redisTemplate.keys(pattern));
        
        log.info("Cleared all chat memories");
    }

    /**
     * Check if session has memory
     */
    public boolean hasMemory(String sessionId) {
        return memoryProvider.hasMemory(sessionId);
    }

    /**
     * Get active session count
     */
    public int getActiveSessionCount() {
        return memoryProvider.getActiveSessionCount();
    }

    /**
     * Get memory statistics
     */
    public MemoryStatistics getMemoryStatistics() {
        return MemoryStatistics.builder()
                .activeSessions(getActiveSessionCount())
                .totalMemoriesCleared(0) // Could be tracked
                .averageMessagesPerSession(calculateAverageMessages())
                .build();
    }

    /**
     * Summarize old messages to free up memory
     */
    public void summarizeOldMessages(String sessionId, int keepLastN) {
        ChatMemory memory = getChatMemory(sessionId);
        List<ChatMessage> messages = memory.messages();
        
        if (messages.size() <= keepLastN) {
            return; // No need to summarize
        }
        
        // This would require implementing summarization logic
        // For now, just trim to the last N messages
        List<ChatMessage> recentMessages = messages.subList(messages.size() - keepLastN, messages.size());
        
        // Clear and re-add recent messages
        memoryProvider.clearMemory(sessionId);
        ChatMemory newMemory = getChatMemory(sessionId);
        recentMessages.forEach(newMemory::add);
        
        log.info("Summarized memory for session {}, keeping last {} messages", sessionId, keepLastN);
    }

    private void persistMemoryToRedis(String sessionId, ChatMemory memory) {
        try {
            String redisKey = MEMORY_KEY_PREFIX + sessionId;
            List<ChatMessage> messages = memory.messages();
            
            redisTemplate.opsForValue().set(redisKey, messages, MEMORY_TTL);
        } catch (Exception e) {
            log.warn("Failed to persist memory to Redis for session {}: {}", sessionId, e.getMessage());
        }
    }

    private double calculateAverageMessages() {
        // Simple implementation - could be enhanced
        int totalSessions = getActiveSessionCount();
        if (totalSessions == 0) return 0.0;
        
        return 10.0; // Placeholder - implement proper calculation
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class MemoryStatistics {
        private int activeSessions;
        private long totalMemoriesCleared;
        private double averageMessagesPerSession;
        private long totalTokensUsed;
    }
}