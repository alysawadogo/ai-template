package com.template.core.config;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiTokenizer;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "langchain4j", name = "enabled", havingValue = "true", matchIfMissing = false)
public class LangChain4jConfig {

    @Value("${langchain4j.openai.api-key}")
    private String openAiApiKey;

    @Value("${langchain4j.openai.model-name:gpt-4o-mini}")
    private String modelName;

    @Value("${langchain4j.openai.temperature:0.7}")
    private Double temperature;

    @Value("${langchain4j.openai.max-tokens:2000}")
    private Integer maxTokens;

    @Value("${langchain4j.openai.timeout:60}")
    private Integer timeout;

    @Value("${langchain4j.openai.max-retries:3}")
    private Integer maxRetries;

    @Value("${langchain4j.openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    @Value("${langchain4j.memory.max-messages:20}")
    private Integer maxMessages;

    @Value("${langchain4j.embedding.model:text-embedding-3-small}")
    private String embeddingModel;

    @Value("${langchain4j.embedding.dimensions:1536}")
    private Integer embeddingDimensions;

    @Bean
    @Primary
    public ChatLanguageModel chatLanguageModel() {
        log.info("Initializing LangChain4j OpenAI Chat Model with model: {}", modelName);
        
        return OpenAiChatModel.builder()
                .apiKey(openAiApiKey)
                .modelName(modelName)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .timeout(Duration.ofSeconds(timeout))
                .maxRetries(maxRetries)
                .baseUrl(baseUrl)
                .logRequests(log.isDebugEnabled())
                .logResponses(log.isDebugEnabled())
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel() {
        log.info("Initializing LangChain4j OpenAI Embedding Model with model: {}", embeddingModel);
        
        return OpenAiEmbeddingModel.builder()
                .apiKey(openAiApiKey)
                .modelName(embeddingModel)
                .dimensions(embeddingDimensions)
                .timeout(Duration.ofSeconds(timeout))
                .maxRetries(maxRetries)
                .baseUrl(baseUrl)
                .logRequests(log.isDebugEnabled())
                .logResponses(log.isDebugEnabled())
                .build();
    }

    @Bean
    public OpenAiTokenizer tokenizer() {
        return new OpenAiTokenizer(modelName);
    }

    @Bean
    public ChatMemoryStore chatMemoryStore() {
        return new InMemoryChatMemoryStore();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider() {
        return new ChatMemoryProvider(maxMessages);
    }

    /**
     * Provider for managing chat memories per session/user
     */
    public static class ChatMemoryProvider {
        private final Map<String, ChatMemory> memories = new ConcurrentHashMap<>();
        private final Integer maxMessages;

        public ChatMemoryProvider(Integer maxMessages) {
            this.maxMessages = maxMessages;
        }

        public ChatMemory getChatMemory(String sessionId) {
            return memories.computeIfAbsent(sessionId, 
                id -> MessageWindowChatMemory.withMaxMessages(maxMessages));
        }

        public void clearMemory(String sessionId) {
            memories.remove(sessionId);
        }

        public void clearAllMemories() {
            memories.clear();
        }

        public boolean hasMemory(String sessionId) {
            return memories.containsKey(sessionId);
        }

        public int getActiveSessionCount() {
            return memories.size();
        }
    }

    /**
     * Configuration properties for LangChain4j
     */
    @lombok.Data
    @org.springframework.boot.context.properties.ConfigurationProperties(prefix = "langchain4j")
    public static class LangChain4jProperties {
        private boolean enabled = false;
        private OpenAiProperties openai = new OpenAiProperties();
        private MemoryProperties memory = new MemoryProperties();
        private EmbeddingProperties embedding = new EmbeddingProperties();
        private VectorStoreProperties vectorStore = new VectorStoreProperties();

        @lombok.Data
        public static class OpenAiProperties {
            private String apiKey;
            private String modelName = "gpt-4o-mini";
            private Double temperature = 0.7;
            private Integer maxTokens = 2000;
            private Integer timeout = 60;
            private Integer maxRetries = 3;
            private String baseUrl = "https://api.openai.com/v1";
            private String organizationId;
        }

        @lombok.Data
        public static class MemoryProperties {
            private Integer maxMessages = 20;
            private String type = "window"; // window, token-window, summary
            private Integer maxTokens = 2000;
        }

        @lombok.Data
        public static class EmbeddingProperties {
            private String model = "text-embedding-3-small";
            private Integer dimensions = 1536;
            private boolean enabled = false;
        }

        @lombok.Data
        public static class VectorStoreProperties {
            private String type = "in-memory"; // in-memory, pgvector, redis
            private boolean enabled = false;
            private String collectionName = "embeddings";
        }
    }
}