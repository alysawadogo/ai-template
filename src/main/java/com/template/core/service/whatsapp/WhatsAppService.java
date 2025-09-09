package com.template.core.service.whatsapp;

import com.template.core.dto.whatsapp.WhatsAppMessage;
import com.template.core.dto.whatsapp.WhatsAppWebhookRequest;
import com.template.core.dto.whatsapp.TwilioWhatsAppWebhookRequest;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Generic WhatsApp service interface for different providers
 */
public interface WhatsAppService {
    
    /**
     * Send a text message
     */
    Mono<String> sendTextMessage(String to, String message);
    
    /**
     * Send a message with quick reply buttons
     */
    Mono<String> sendButtonMessage(String to, String message, List<QuickReplyButton> buttons);
    
    /**
     * Send a message with a list menu
     */
    Mono<String> sendListMessage(String to, String message, String buttonText, List<ListSection> sections);
    
    /**
     * Send an image message
     */
    Mono<String> sendImageMessage(String to, String imageUrl, String caption);
    
    /**
     * Send a video message
     */
    Mono<String> sendVideoMessage(String to, String videoUrl, String caption);
    
    /**
     * Send a document message
     */
    Mono<String> sendDocumentMessage(String to, String documentUrl, String filename, String caption);
    
    /**
     * Send a location message
     */
    Mono<String> sendLocationMessage(String to, double latitude, double longitude, String name, String address);
    
    /**
     * Send a template message
     */
    Mono<String> sendTemplateMessage(String to, String templateName, String languageCode, Map<String, String> parameters);
    
    /**
     * Process incoming webhook request (Business API format)
     */
    Mono<Void> processWebhook(WhatsAppWebhookRequest request);
    
    /**
     * Process incoming webhook request (Twilio format)
     */
    Mono<Void> processTwilioWebhook(TwilioWhatsAppWebhookRequest request);
    
    /**
     * Parse incoming message to generic format
     */
    WhatsAppMessage parseIncomingMessage(Object webhookRequest);
    
    /**
     * Check if webhook request is valid
     */
    boolean validateWebhook(String signature, String payload);
    
    /**
     * Get webhook verification challenge response
     */
    String getWebhookChallenge(String mode, String token, String challenge);
    
    /**
     * Set typing indicator
     */
    Mono<Void> sendTypingIndicator(String to);
    
    /**
     * Mark message as read
     */
    Mono<Void> markMessageAsRead(String messageId);
    
    /**
     * Get message status
     */
    Mono<MessageStatus> getMessageStatus(String messageId);
    
    /**
     * Get media URL for media message
     */
    Mono<String> getMediaUrl(String mediaId);
    
    /**
     * Download media file
     */
    Mono<byte[]> downloadMedia(String mediaUrl);
    
    /**
     * Quick reply button structure
     */
    record QuickReplyButton(String id, String title) {}
    
    /**
     * List section structure
     */
    record ListSection(String title, List<ListRow> rows) {}
    
    /**
     * List row structure
     */
    record ListRow(String id, String title, String description) {}
    
    /**
     * Message status enum
     */
    enum MessageStatus {
        SENT, DELIVERED, READ, FAILED
    }
    
    /**
     * Provider type enum
     */
    enum Provider {
        BUSINESS_API, TWILIO, CLOUD_API
    }
    
    /**
     * Get the provider type
     */
    Provider getProvider();
}