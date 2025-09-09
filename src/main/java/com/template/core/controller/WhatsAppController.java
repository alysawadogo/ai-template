package com.template.core.controller;

import com.template.core.annotation.RateLimited;
import com.template.core.dto.BaseResponse;
import com.template.core.dto.whatsapp.WhatsAppWebhookRequest;
import com.template.core.dto.whatsapp.TwilioWhatsAppWebhookRequest;
import com.template.core.service.whatsapp.WhatsAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * WhatsApp webhook and API controller
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/whatsapp")
@Tag(name = "WhatsApp", description = "WhatsApp integration endpoints")
@RequiredArgsConstructor
public class WhatsAppController {

    // Inject the appropriate WhatsApp service based on configuration
    @Qualifier("twilioWhatsAppService")
    private final WhatsAppService twilioWhatsAppService;
    
    @Qualifier("businessApiWhatsAppService")
    private final WhatsAppService businessApiWhatsAppService;

    @Value("${whatsapp.active-provider:twilio}")
    private String activeProvider;

    /**
     * WhatsApp Business API webhook endpoint
     */
    @PostMapping("/webhook")
    @Operation(summary = "WhatsApp Business API webhook", description = "Handle incoming WhatsApp messages via Business API")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Webhook processed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid webhook payload"),
        @ApiResponse(responseCode = "401", description = "Invalid signature")
    })
    @RateLimited(value = 1000, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<String>> handleBusinessApiWebhook(
            @RequestBody WhatsAppWebhookRequest request,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature) {
        
        log.info("Received WhatsApp Business API webhook");
        
        return getActiveService().processWebhook(request)
                .then(Mono.just(ResponseEntity.ok("OK")))
                .onErrorResume(error -> {
                    log.error("Error processing Business API webhook: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.badRequest().body("Error processing webhook"));
                });
    }

    /**
     * WhatsApp Business API webhook verification
     */
    @GetMapping("/webhook")
    @Operation(summary = "Webhook verification", description = "Verify WhatsApp webhook endpoint")
    public ResponseEntity<String> verifyWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.challenge") String challenge,
            @RequestParam("hub.verify_token") String token) {
        
        log.info("Webhook verification request - mode: {}, token: {}", mode, token);
        
        String response = getActiveService().getWebhookChallenge(mode, token, challenge);
        if (response != null) {
            return ResponseEntity.ok(response);
        }
        
        return ResponseEntity.badRequest().body("Verification failed");
    }

    /**
     * Twilio WhatsApp webhook endpoint
     */
    @PostMapping("/twilio/webhook")
    @Operation(summary = "Twilio WhatsApp webhook", description = "Handle incoming WhatsApp messages via Twilio")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Webhook processed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid webhook payload")
    })
    @RateLimited(value = 500, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<ResponseEntity<String>> handleTwilioWebhook(
            TwilioWhatsAppWebhookRequest request,
            @RequestHeader(value = "X-Twilio-Signature", required = false) String signature) {
        
        log.info("Received Twilio WhatsApp webhook from: {}", request.getCleanFromNumber());
        
        return twilioWhatsAppService.processTwilioWebhook(request)
                .then(Mono.just(ResponseEntity.ok("OK")))
                .onErrorResume(error -> {
                    log.error("Error processing Twilio webhook: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.badRequest().body("Error processing webhook"));
                });
    }

    /**
     * Send text message
     */
    @PostMapping("/messages/text")
    @Operation(summary = "Send text message", description = "Send a text message via WhatsApp")
    @RateLimited(value = 100, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<String>>> sendTextMessage(
            @RequestBody Map<String, String> request) {
        
        String to = request.get("to");
        String message = request.get("message");
        
        if (to == null || message == null) {
            return Mono.just(ResponseEntity.badRequest()
                    .body(BaseResponse.error("Missing 'to' or 'message' field", 400)));
        }

        return getActiveService().sendTextMessage(to, message)
                .map(messageId -> ResponseEntity.ok(BaseResponse.success(messageId, "Message sent successfully")))
                .onErrorResume(error -> {
                    log.error("Error sending text message: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to send message", 500)));
                });
    }

    /**
     * Send button message
     */
    @PostMapping("/messages/buttons")
    @Operation(summary = "Send button message", description = "Send a message with quick reply buttons")
    @RateLimited(value = 50, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<String>>> sendButtonMessage(
            @RequestBody ButtonMessageRequest request) {
        
        return getActiveService().sendButtonMessage(request.to(), request.message(), request.buttons())
                .map(messageId -> ResponseEntity.ok(BaseResponse.success(messageId, "Button message sent successfully")))
                .onErrorResume(error -> {
                    log.error("Error sending button message: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to send button message", 500)));
                });
    }

    /**
     * Send list message
     */
    @PostMapping("/messages/list")
    @Operation(summary = "Send list message", description = "Send a message with a list menu")
    @RateLimited(value = 50, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<String>>> sendListMessage(
            @RequestBody ListMessageRequest request) {
        
        return getActiveService().sendListMessage(request.to(), request.message(), request.buttonText(), request.sections())
                .map(messageId -> ResponseEntity.ok(BaseResponse.success(messageId, "List message sent successfully")))
                .onErrorResume(error -> {
                    log.error("Error sending list message: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to send list message", 500)));
                });
    }

    /**
     * Send image message
     */
    @PostMapping("/messages/image")
    @Operation(summary = "Send image message", description = "Send an image message via WhatsApp")
    @RateLimited(value = 30, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<String>>> sendImageMessage(
            @RequestBody Map<String, String> request) {
        
        String to = request.get("to");
        String imageUrl = request.get("imageUrl");
        String caption = request.get("caption");
        
        if (to == null || imageUrl == null) {
            return Mono.just(ResponseEntity.badRequest()
                    .body(BaseResponse.error("Missing 'to' or 'imageUrl' field", 400)));
        }

        return getActiveService().sendImageMessage(to, imageUrl, caption)
                .map(messageId -> ResponseEntity.ok(BaseResponse.success(messageId, "Image message sent successfully")))
                .onErrorResume(error -> {
                    log.error("Error sending image message: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to send image message", 500)));
                });
    }

    /**
     * Send template message
     */
    @PostMapping("/messages/template")
    @Operation(summary = "Send template message", description = "Send a template message via WhatsApp")
    @RateLimited(value = 20, window = 1, timeUnit = TimeUnit.MINUTES, perUser = true)
    public Mono<ResponseEntity<BaseResponse<String>>> sendTemplateMessage(
            @RequestBody TemplateMessageRequest request) {
        
        return getActiveService().sendTemplateMessage(request.to(), request.templateName(), request.languageCode(), request.parameters())
                .map(messageId -> ResponseEntity.ok(BaseResponse.success(messageId, "Template message sent successfully")))
                .onErrorResume(error -> {
                    log.error("Error sending template message: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to send template message", 500)));
                });
    }

    /**
     * Get message status
     */
    @GetMapping("/messages/{messageId}/status")
    @Operation(summary = "Get message status", description = "Get the delivery status of a message")
    public Mono<ResponseEntity<BaseResponse<WhatsAppService.MessageStatus>>> getMessageStatus(
            @Parameter(description = "Message ID") @PathVariable String messageId) {
        
        return getActiveService().getMessageStatus(messageId)
                .map(status -> ResponseEntity.ok(BaseResponse.success(status)))
                .onErrorResume(error -> {
                    log.error("Error getting message status: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to get message status", 500)));
                });
    }

    /**
     * Mark message as read
     */
    @PostMapping("/messages/{messageId}/read")
    @Operation(summary = "Mark message as read", description = "Mark a received message as read")
    public Mono<ResponseEntity<BaseResponse<Void>>> markMessageAsRead(
            @Parameter(description = "Message ID") @PathVariable String messageId) {
        
        return getActiveService().markMessageAsRead(messageId)
                .then(Mono.just(ResponseEntity.ok(BaseResponse.<Void>builder()
                        .success(true)
                        .message("Message marked as read")
                        .build())))
                .onErrorResume(error -> {
                    log.error("Error marking message as read: {}", error.getMessage(), error);
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(BaseResponse.error("Failed to mark message as read", 500)));
                });
    }

    /**
     * Get service information
     */
    @GetMapping("/info")
    @Operation(summary = "Get service info", description = "Get information about the active WhatsApp service")
    public ResponseEntity<BaseResponse<Map<String, String>>> getServiceInfo() {
        WhatsAppService service = getActiveService();
        
        Map<String, String> info = Map.of(
                "provider", service.getProvider().name(),
                "active", activeProvider,
                "status", "operational"
        );
        
        return ResponseEntity.ok(BaseResponse.success(info));
    }

    // Helper method to get the active service
    private WhatsAppService getActiveService() {
        return switch (activeProvider.toLowerCase()) {
            case "business-api", "business", "meta" -> businessApiWhatsAppService;
            case "twilio" -> twilioWhatsAppService;
            default -> twilioWhatsAppService; // Default fallback
        };
    }

    // Request DTOs
    public record ButtonMessageRequest(
            String to,
            String message,
            List<WhatsAppService.QuickReplyButton> buttons
    ) {}

    public record ListMessageRequest(
            String to,
            String message,
            String buttonText,
            List<WhatsAppService.ListSection> sections
    ) {}

    public record TemplateMessageRequest(
            String to,
            String templateName,
            String languageCode,
            Map<String, String> parameters
    ) {}
}