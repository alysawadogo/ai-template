package com.template.core.controller;

import com.template.core.annotation.RateLimited;
import com.template.core.dto.BaseResponse;
import com.template.core.dto.ai.*;
import com.template.core.service.ai.AIService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "AI Services", description = "AI-powered text processing and generation endpoints")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "langchain4j", name = "enabled", havingValue = "true", matchIfMissing = false)
public class AIController {

    private final AIService aiService;

    @PostMapping("/chat")
    @Operation(summary = "Generate chat completion", description = "Generate AI response for a chat message")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Chat response generated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
        @ApiResponse(responseCode = "500", description = "AI service error")
    })
    @RateLimited(value = 20, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<ChatResponse>>> chat(@Valid @RequestBody ChatRequest request) {
        log.info("Processing chat request: {}", request.getMessage());
        
        return aiService.chat(request)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to process chat request", 500)));
    }

    @PostMapping("/chat/stream")
    @Operation(summary = "Generate streaming chat completion", description = "Generate AI response with streaming output")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Streaming response initiated"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @RateLimited(value = 10, window = 1, timeUnit = TimeUnit.MINUTES)
    public Flux<String> streamChat(@Valid @RequestBody ChatRequest request) {
        log.info("Processing streaming chat request");
        
        return aiService.streamChat(request)
                .onErrorReturn("Error processing request");
    }

    @PostMapping("/chat/{sessionId}")
    @Operation(summary = "Chat with memory", description = "Generate AI response with conversation memory")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Chat response with memory generated"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @RateLimited(value = 30, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<ChatResponse>>> chatWithMemory(
            @Parameter(description = "Session ID for memory context") @PathVariable String sessionId,
            @Valid @RequestBody ChatRequest request) {
        
        log.info("Processing chat with memory for session: {}", sessionId);
        
        return aiService.chatWithMemory(sessionId, request)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to process chat with memory", 500)));
    }

    @DeleteMapping("/chat/{sessionId}/memory")
    @Operation(summary = "Clear chat memory", description = "Clear conversation memory for a session")
    @RateLimited(value = 10, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<Void>>> clearMemory(
            @Parameter(description = "Session ID") @PathVariable String sessionId) {
        
        log.info("Clearing memory for session: {}", sessionId);
        
        return aiService.clearMemory(sessionId)
                .map(response -> ResponseEntity.ok(BaseResponse.<Void>builder()
                        .success(true)
                        .message("Memory cleared successfully")
                        .build()))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to clear memory", 500)));
    }

    @PostMapping("/embeddings")
    @Operation(summary = "Generate text embeddings", description = "Generate vector embeddings for text")
    @RateLimited(value = 50, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<EmbeddingResponse>>> generateEmbedding(
            @RequestBody String text) {
        
        return aiService.generateEmbedding(text)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to generate embedding", 500)));
    }

    @PostMapping("/embeddings/batch")
    @Operation(summary = "Generate batch embeddings", description = "Generate embeddings for multiple texts")
    @RateLimited(value = 10, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<List<EmbeddingResponse>>>> generateEmbeddings(
            @RequestBody List<String> texts) {
        
        return aiService.generateEmbeddings(texts)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to generate embeddings", 500)));
    }

    @PostMapping("/sentiment")
    @Operation(summary = "Analyze sentiment", description = "Analyze sentiment of text")
    @RateLimited(value = 100, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<SentimentResponse>>> analyzeSentiment(
            @RequestBody String text) {
        
        return aiService.analyzeSentiment(text)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to analyze sentiment", 500)));
    }

    @PostMapping("/summarize")
    @Operation(summary = "Summarize text", description = "Generate summary of provided text")
    @RateLimited(value = 20, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<SummaryResponse>>> summarize(
            @RequestParam String text,
            @RequestParam(required = false) Integer maxLength,
            @RequestParam(required = false) String style) {
        
        SummaryOptions options = SummaryOptions.builder()
                .maxLength(maxLength)
                .style(style)
                .build();
        
        return aiService.summarize(text, options)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to summarize text", 500)));
    }

    @PostMapping("/entities")
    @Operation(summary = "Extract entities", description = "Extract named entities from text")
    @RateLimited(value = 50, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<EntityExtractionResponse>>> extractEntities(
            @RequestBody String text) {
        
        return aiService.extractEntities(text)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to extract entities", 500)));
    }

    @PostMapping("/translate")
    @Operation(summary = "Translate text", description = "Translate text to target language")
    @RateLimited(value = 30, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<TranslationResponse>>> translate(
            @RequestParam String text,
            @RequestParam String targetLanguage) {
        
        return aiService.translate(text, targetLanguage)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to translate text", 500)));
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate text", description = "Generate text based on prompt")
    @RateLimited(value = 15, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<GenerationResponse>>> generate(
            @Valid @RequestBody GenerationRequest request) {
        
        return aiService.generate(request)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to generate text", 500)));
    }

    @PostMapping("/answer")
    @Operation(summary = "Answer question", description = "Answer question based on context")
    @RateLimited(value = 25, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<AnswerResponse>>> answerQuestion(
            @RequestParam String question,
            @RequestParam String context) {
        
        return aiService.answerQuestion(question, context)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to answer question", 500)));
    }

    @PostMapping("/classify")
    @Operation(summary = "Classify text", description = "Classify text into categories")
    @RateLimited(value = 40, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<ClassificationResponse>>> classify(
            @RequestParam String text,
            @RequestParam List<String> categories) {
        
        return aiService.classify(text, categories)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to classify text", 500)));
    }

    @PostMapping("/fact-check")
    @Operation(summary = "Fact check claim", description = "Verify the truthfulness of a claim")
    @RateLimited(value = 10, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<FactCheckResponse>>> factCheck(
            @RequestParam String claim,
            @RequestBody(required = false) java.util.Map<String, Object> context) {
        
        return aiService.factCheck(claim, context)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to fact check claim", 500)));
    }

    @PostMapping("/moderate")
    @Operation(summary = "Moderate content", description = "Check content for safety issues")
    @RateLimited(value = 60, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<ModerationResponse>>> moderate(
            @RequestBody String content) {
        
        return aiService.moderate(content)
                .map(response -> ResponseEntity.ok(BaseResponse.success(response)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to moderate content", 500)));
    }

    @PostMapping("/tokens/count")
    @Operation(summary = "Count tokens", description = "Count tokens in text")
    @RateLimited(value = 100, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<BaseResponse<Integer>>> countTokens(@RequestBody String text) {
        
        return aiService.countTokens(text)
                .map(count -> ResponseEntity.ok(BaseResponse.success(count)))
                .onErrorReturn(ResponseEntity.internalServerError()
                        .body(BaseResponse.error("Failed to count tokens", 500)));
    }

    @GetMapping("/health")
    @Operation(summary = "AI service health check", description = "Check if AI services are operational")
    public Mono<ResponseEntity<BaseResponse<String>>> health() {
        // Simple health check - could be enhanced to test actual AI service
        return Mono.just(ResponseEntity.ok(BaseResponse.success("AI services are operational")));
    }
}