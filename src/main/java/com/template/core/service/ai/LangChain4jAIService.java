package com.template.core.service.ai;

import com.template.core.config.LangChain4jConfig;
import com.template.core.dto.ai.*;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiTokenizer;
import dev.langchain4j.model.output.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "langchain4j", name = "enabled", havingValue = "true", matchIfMissing = false)
public class LangChain4jAIService implements AIService {

    private final ChatLanguageModel chatModel;
    private final EmbeddingModel embeddingModel;
    private final OpenAiTokenizer tokenizer;
    private final LangChain4jConfig.ChatMemoryProvider memoryProvider;

    @Override
    public Mono<ChatResponse> chat(ChatRequest request) {
        return Mono.fromCallable(() -> {
            log.debug("Processing chat request: {}", request.getMessage());
            
            Response<AiMessage> response = chatModel.generate(
                UserMessage.from(request.getMessage())
            );
            
            return ChatResponse.builder()
                    .message(response.content().text())
                    .tokens(response.tokenUsage() != null ? response.tokenUsage().totalTokenCount() : null)
                    .model(response.metadata() != null ? response.metadata().get("model") : null)
                    .finishReason(response.finishReason() != null ? response.finishReason().name() : null)
                    .build();
        });
    }

    @Override
    public Flux<String> streamChat(ChatRequest request) {
        return Flux.create(sink -> {
            try {
                // Note: Streaming requires specific model configuration
                // This is a simplified implementation
                String response = chatModel.generate(request.getMessage());
                
                // Simulate streaming by splitting response into chunks
                String[] words = response.split(" ");
                for (String word : words) {
                    sink.next(word + " ");
                }
                sink.complete();
            } catch (Exception e) {
                sink.error(e);
            }
        }).delayElements(Duration.ofMillis(50)); // Simulate streaming delay
    }

    @Override
    public Mono<ChatResponse> chatWithMemory(String sessionId, ChatRequest request) {
        return Mono.fromCallable(() -> {
            log.debug("Processing chat with memory for session: {}", sessionId);
            
            ChatMemory memory = memoryProvider.getChatMemory(sessionId);
            memory.add(UserMessage.from(request.getMessage()));
            
            Response<AiMessage> response = chatModel.generate(memory.messages());
            memory.add(response.content());
            
            return ChatResponse.builder()
                    .message(response.content().text())
                    .sessionId(sessionId)
                    .tokens(response.tokenUsage() != null ? response.tokenUsage().totalTokenCount() : null)
                    .build();
        });
    }

    @Override
    @Cacheable(value = "embeddings", key = "#text.hashCode()")
    public Mono<EmbeddingResponse> generateEmbedding(String text) {
        return Mono.fromCallable(() -> {
            var embedding = embeddingModel.embed(text);
            
            return EmbeddingResponse.builder()
                    .text(text)
                    .embedding(embedding.content().vector())
                    .dimensions(embedding.content().dimension())
                    .build();
        });
    }

    @Override
    public Mono<List<EmbeddingResponse>> generateEmbeddings(List<String> texts) {
        return Flux.fromIterable(texts)
                .flatMap(this::generateEmbedding)
                .collectList();
    }

    @Override
    public Mono<SentimentResponse> analyzeSentiment(String text) {
        return Mono.fromCallable(() -> {
            String prompt = String.format(
                "Analyze the sentiment of the following text. " +
                "Respond with only one word: POSITIVE, NEGATIVE, or NEUTRAL.\n\n" +
                "Text: %s", text
            );
            
            String response = chatModel.generate(prompt);
            String sentiment = response.trim().toUpperCase();
            
            // Calculate confidence based on response
            double confidence = calculateConfidence(sentiment);
            
            return SentimentResponse.builder()
                    .text(text)
                    .sentiment(sentiment)
                    .confidence(confidence)
                    .build();
        });
    }

    @Override
    public Mono<SummaryResponse> summarize(String text, SummaryOptions options) {
        return Mono.fromCallable(() -> {
            String prompt = buildSummaryPrompt(text, options);
            String summary = chatModel.generate(prompt);
            
            return SummaryResponse.builder()
                    .originalText(text)
                    .summary(summary)
                    .compressionRatio(calculateCompressionRatio(text, summary))
                    .build();
        });
    }

    @Override
    public Mono<EntityExtractionResponse> extractEntities(String text) {
        return Mono.fromCallable(() -> {
            String prompt = String.format(
                "Extract all named entities from the following text. " +
                "Return them in JSON format with categories (PERSON, ORGANIZATION, LOCATION, DATE, OTHER).\n\n" +
                "Text: %s", text
            );
            
            String response = chatModel.generate(prompt);
            
            return EntityExtractionResponse.builder()
                    .text(text)
                    .entities(parseEntities(response))
                    .build();
        });
    }

    @Override
    public Mono<TranslationResponse> translate(String text, String targetLanguage) {
        return Mono.fromCallable(() -> {
            String prompt = String.format(
                "Translate the following text to %s. Return only the translation.\n\n" +
                "Text: %s", targetLanguage, text
            );
            
            String translation = chatModel.generate(prompt);
            
            return TranslationResponse.builder()
                    .originalText(text)
                    .translatedText(translation)
                    .targetLanguage(targetLanguage)
                    .build();
        });
    }

    @Override
    public Mono<GenerationResponse> generate(GenerationRequest request) {
        return Mono.fromCallable(() -> {
            String prompt = buildGenerationPrompt(request);
            String generated = chatModel.generate(prompt);
            
            return GenerationResponse.builder()
                    .prompt(request.getPrompt())
                    .generatedText(generated)
                    .parameters(request.getParameters())
                    .build();
        });
    }

    @Override
    public Mono<AnswerResponse> answerQuestion(String question, String context) {
        return Mono.fromCallable(() -> {
            String prompt = String.format(
                "Based on the following context, answer the question. " +
                "If the answer cannot be found in the context, say 'I cannot answer based on the given context.'\n\n" +
                "Context: %s\n\n" +
                "Question: %s", context, question
            );
            
            String answer = chatModel.generate(prompt);
            
            return AnswerResponse.builder()
                    .question(question)
                    .answer(answer)
                    .context(context)
                    .build();
        });
    }

    @Override
    public Mono<ClassificationResponse> classify(String text, List<String> categories) {
        return Mono.fromCallable(() -> {
            String categoriesStr = String.join(", ", categories);
            String prompt = String.format(
                "Classify the following text into one of these categories: %s\n" +
                "Return only the category name.\n\n" +
                "Text: %s", categoriesStr, text
            );
            
            String category = chatModel.generate(prompt).trim();
            
            return ClassificationResponse.builder()
                    .text(text)
                    .category(category)
                    .categories(categories)
                    .confidence(categories.contains(category) ? 0.9 : 0.5)
                    .build();
        });
    }

    @Override
    public Mono<FactCheckResponse> factCheck(String claim, Map<String, Object> context) {
        return Mono.fromCallable(() -> {
            String contextStr = context != null ? context.toString() : "No additional context";
            String prompt = String.format(
                "Fact-check the following claim. Provide a verdict (TRUE, FALSE, PARTIALLY_TRUE, UNVERIFIABLE) " +
                "and a brief explanation.\n\n" +
                "Claim: %s\n" +
                "Context: %s", claim, contextStr
            );
            
            String response = chatModel.generate(prompt);
            
            return parseFactCheckResponse(claim, response);
        });
    }

    @Override
    public Mono<ModerationResponse> moderate(String content) {
        return Mono.fromCallable(() -> {
            String prompt = String.format(
                "Analyze the following content for safety issues. " +
                "Check for: harmful content, hate speech, violence, adult content, etc. " +
                "Respond with SAFE or UNSAFE and list any issues found.\n\n" +
                "Content: %s", content
            );
            
            String response = chatModel.generate(prompt);
            boolean safe = response.toUpperCase().contains("SAFE") && !response.toUpperCase().contains("UNSAFE");
            
            return ModerationResponse.builder()
                    .content(content)
                    .safe(safe)
                    .issues(safe ? List.of() : extractIssues(response))
                    .build();
        });
    }

    @Override
    public Mono<Void> clearMemory(String sessionId) {
        return Mono.fromRunnable(() -> {
            memoryProvider.clearMemory(sessionId);
            log.info("Cleared memory for session: {}", sessionId);
        });
    }

    @Override
    public Mono<Integer> countTokens(String text) {
        return Mono.fromCallable(() -> tokenizer.estimateTokenCountInText(text));
    }

    // Helper methods
    private String buildSummaryPrompt(String text, SummaryOptions options) {
        StringBuilder prompt = new StringBuilder("Summarize the following text");
        
        if (options != null) {
            if (options.getMaxLength() != null) {
                prompt.append(" in no more than ").append(options.getMaxLength()).append(" words");
            }
            if (options.getStyle() != null) {
                prompt.append(" in a ").append(options.getStyle()).append(" style");
            }
        }
        
        prompt.append(":\n\n").append(text);
        return prompt.toString();
    }

    private String buildGenerationPrompt(GenerationRequest request) {
        StringBuilder prompt = new StringBuilder(request.getPrompt());
        
        if (request.getParameters() != null) {
            if (request.getParameters().containsKey("style")) {
                prompt.append("\nStyle: ").append(request.getParameters().get("style"));
            }
            if (request.getParameters().containsKey("tone")) {
                prompt.append("\nTone: ").append(request.getParameters().get("tone"));
            }
            if (request.getParameters().containsKey("length")) {
                prompt.append("\nLength: ").append(request.getParameters().get("length"));
            }
        }
        
        return prompt.toString();
    }

    private double calculateConfidence(String sentiment) {
        // Simple confidence calculation
        return sentiment.matches("POSITIVE|NEGATIVE|NEUTRAL") ? 0.85 : 0.5;
    }

    private double calculateCompressionRatio(String original, String summary) {
        return (double) summary.length() / original.length();
    }

    private List<EntityExtractionResponse.Entity> parseEntities(String response) {
        // Simplified entity parsing - in production, use proper JSON parsing
        return List.of();
    }

    private FactCheckResponse parseFactCheckResponse(String claim, String response) {
        String verdict = "UNVERIFIABLE";
        String explanation = response;
        
        if (response.toUpperCase().contains("TRUE")) {
            verdict = "TRUE";
        } else if (response.toUpperCase().contains("FALSE")) {
            verdict = "FALSE";
        } else if (response.toUpperCase().contains("PARTIALLY")) {
            verdict = "PARTIALLY_TRUE";
        }
        
        return FactCheckResponse.builder()
                .claim(claim)
                .verdict(verdict)
                .explanation(explanation)
                .confidence(0.75)
                .sources(List.of())
                .build();
    }

    private List<String> extractIssues(String response) {
        // Simplified issue extraction
        return List.of(response);
    }
}