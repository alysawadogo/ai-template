package com.template.core.service.ai;

import com.template.core.dto.ai.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Core AI service interface for handling AI operations
 */
public interface AIService {
    
    /**
     * Generate a chat completion
     */
    Mono<ChatResponse> chat(ChatRequest request);
    
    /**
     * Generate a streaming chat completion
     */
    Flux<String> streamChat(ChatRequest request);
    
    /**
     * Generate a chat completion with memory/context
     */
    Mono<ChatResponse> chatWithMemory(String sessionId, ChatRequest request);
    
    /**
     * Generate embeddings for text
     */
    Mono<EmbeddingResponse> generateEmbedding(String text);
    
    /**
     * Generate embeddings for multiple texts
     */
    Mono<List<EmbeddingResponse>> generateEmbeddings(List<String> texts);
    
    /**
     * Analyze sentiment of text
     */
    Mono<SentimentResponse> analyzeSentiment(String text);
    
    /**
     * Summarize text
     */
    Mono<SummaryResponse> summarize(String text, SummaryOptions options);
    
    /**
     * Extract entities from text
     */
    Mono<EntityExtractionResponse> extractEntities(String text);
    
    /**
     * Translate text
     */
    Mono<TranslationResponse> translate(String text, String targetLanguage);
    
    /**
     * Generate text based on a prompt
     */
    Mono<GenerationResponse> generate(GenerationRequest request);
    
    /**
     * Answer a question based on provided context
     */
    Mono<AnswerResponse> answerQuestion(String question, String context);
    
    /**
     * Classify text into categories
     */
    Mono<ClassificationResponse> classify(String text, List<String> categories);
    
    /**
     * Fact-check a claim
     */
    Mono<FactCheckResponse> factCheck(String claim, Map<String, Object> context);
    
    /**
     * Moderate content for safety
     */
    Mono<ModerationResponse> moderate(String content);
    
    /**
     * Clear chat memory for a session
     */
    Mono<Void> clearMemory(String sessionId);
    
    /**
     * Get token count for text
     */
    Mono<Integer> countTokens(String text);
}