package com.template.core.dto.whatsapp;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Generic WhatsApp message structure
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WhatsAppMessage {
    
    private String from;
    private String to;
    private String messageId;
    private MessageType type;
    private String content;
    private String caption;
    private String mediaUrl;
    private String mediaType;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;
    private boolean isForwarded;
    private String profileName;
    
    public enum MessageType {
        TEXT, IMAGE, VIDEO, AUDIO, DOCUMENT, LOCATION, CONTACT, STICKER, INTERACTIVE
    }
    
    /**
     * Check if message contains media
     */
    public boolean hasMedia() {
        return type != null && (type == MessageType.IMAGE || type == MessageType.VIDEO || 
                               type == MessageType.AUDIO || type == MessageType.DOCUMENT);
    }
    
    /**
     * Get clean phone number without WhatsApp prefix
     */
    public String getCleanFrom() {
        if (from == null) return null;
        return from.startsWith("whatsapp:") ? from.substring(9) : from;
    }
    
    /**
     * Get clean phone number without WhatsApp prefix
     */
    public String getCleanTo() {
        if (to == null) return null;
        return to.startsWith("whatsapp:") ? to.substring(9) : to;
    }
}