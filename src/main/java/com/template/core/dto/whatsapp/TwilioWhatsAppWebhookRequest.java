package com.template.core.dto.whatsapp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Twilio WhatsApp webhook request structure
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TwilioWhatsAppWebhookRequest {
    
    @JsonProperty("MessageSid")
    private String messageSid;
    
    @JsonProperty("AccountSid")
    private String accountSid;
    
    @JsonProperty("From")
    private String from;
    
    @JsonProperty("To")
    private String to;
    
    @JsonProperty("Body")
    private String body;
    
    @JsonProperty("NumMedia")
    private String numMedia;
    
    @JsonProperty("MediaUrl0")
    private String mediaUrl0;
    
    @JsonProperty("MediaContentType0")
    private String mediaContentType0;
    
    @JsonProperty("SmsMessageSid")
    private String smsMessageSid;
    
    @JsonProperty("NumSegments")
    private String numSegments;
    
    @JsonProperty("MessageStatus")
    private String messageStatus;
    
    @JsonProperty("ApiVersion")
    private String apiVersion;
    
    @JsonProperty("ProfileName")
    private String profileName;
    
    @JsonProperty("WaId")
    private String waId;
    
    @JsonProperty("SmsStatus")
    private String smsStatus;
    
    @JsonProperty("ButtonText")
    private String buttonText;
    
    @JsonProperty("ButtonPayload")
    private String buttonPayload;
    
    @JsonProperty("ListId")
    private String listId;
    
    @JsonProperty("ListTitle")
    private String listTitle;
    
    @JsonProperty("ListDescription")
    private String listDescription;
    
    /**
     * Get clean phone number without WhatsApp prefix
     */
    public String getCleanFromNumber() {
        if (from == null) return null;
        return from.startsWith("whatsapp:") ? from.substring(9) : from;
    }
    
    /**
     * Get clean phone number without WhatsApp prefix
     */
    public String getCleanToNumber() {
        if (to == null) return null;
        return to.startsWith("whatsapp:") ? to.substring(9) : to;
    }
    
    /**
     * Check if message contains media
     */
    public boolean hasMedia() {
        return numMedia != null && !numMedia.equals("0") && mediaUrl0 != null && !mediaUrl0.isEmpty();
    }
    
    /**
     * Check if message is a button response
     */
    public boolean isButtonResponse() {
        return buttonText != null && !buttonText.isEmpty();
    }
    
    /**
     * Check if message is a list response
     */
    public boolean isListResponse() {
        return listId != null && !listId.isEmpty();
    }
    
    /**
     * Get the actual message content (body, button text, or list title)
     */
    public String getMessageContent() {
        if (body != null && !body.trim().isEmpty()) {
            return body;
        } else if (buttonText != null && !buttonText.trim().isEmpty()) {
            return buttonText;
        } else if (listTitle != null && !listTitle.trim().isEmpty()) {
            return listTitle;
        }
        return null;
    }
}