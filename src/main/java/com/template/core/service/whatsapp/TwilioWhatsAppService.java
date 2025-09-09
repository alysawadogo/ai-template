package com.template.core.service.whatsapp;

import com.template.core.annotation.RateLimited;
import com.template.core.dto.whatsapp.WhatsAppMessage;
import com.template.core.dto.whatsapp.WhatsAppWebhookRequest;
import com.template.core.dto.whatsapp.TwilioWhatsAppWebhookRequest;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Twilio WhatsApp service implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "whatsapp.twilio", name = "enabled", havingValue = "true", matchIfMissing = false)
public class TwilioWhatsAppService implements WhatsAppService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final WebClient.Builder webClientBuilder;

    @Value("${whatsapp.twilio.account-sid}")
    private String accountSid;

    @Value("${whatsapp.twilio.auth-token}")
    private String authToken;

    @Value("${whatsapp.twilio.from-number}")
    private String fromNumber;

    @Value("${whatsapp.twilio.sandbox-mode:true}")
    private boolean sandboxMode;

    @Value("${whatsapp.twilio.webhook-url:}")
    private String webhookUrl;

    @PostConstruct
    public void initializeTwilio() {
        try {
            Twilio.init(accountSid, authToken);
            log.info("Twilio initialized successfully with account SID: {}", accountSid);
            log.info("Twilio WhatsApp From number: {}", fromNumber);
            log.info("Sandbox mode: {}", sandboxMode);
        } catch (Exception e) {
            log.error("Failed to initialize Twilio: {}", e.getMessage(), e);
        }
    }

    @Override
    @RateLimited(value = 100, window = 1, timeUnit = TimeUnit.MINUTES)
    public Mono<String> sendTextMessage(String to, String message) {
        return Mono.fromCallable(() -> {
            try {
                String toNumber = formatPhoneNumber(to);
                String fromNumberFormatted = formatPhoneNumber(fromNumber);

                log.debug("Sending WhatsApp message from {} to {}", fromNumberFormatted, toNumber);

                Message twilioMessage = Message.creator(
                        new PhoneNumber(toNumber),
                        new PhoneNumber(fromNumberFormatted),
                        message
                ).create();

                log.info("Message sent successfully via Twilio with SID: {}", twilioMessage.getSid());
                return twilioMessage.getSid();

            } catch (Exception e) {
                log.error("Failed to send WhatsApp message to {}: {}", to, e.getMessage(), e);
                throw new RuntimeException("Failed to send WhatsApp message", e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> sendButtonMessage(String to, String message, List<QuickReplyButton> buttons) {
        // Twilio doesn't support interactive buttons in the same way as Business API
        // Fallback to text message with numbered options
        StringBuilder messageBuilder = new StringBuilder(message);
        messageBuilder.append("\n\n");
        
        for (int i = 0; i < buttons.size(); i++) {
            messageBuilder.append(String.format("%d. %s\n", i + 1, buttons.get(i).title()));
        }
        
        return sendTextMessage(to, messageBuilder.toString());
    }

    @Override
    public Mono<String> sendListMessage(String to, String message, String buttonText, List<ListSection> sections) {
        // Twilio doesn't support list messages - convert to text with options
        StringBuilder messageBuilder = new StringBuilder(message);
        messageBuilder.append("\n\n");
        
        int optionNumber = 1;
        for (ListSection section : sections) {
            if (section.title() != null) {
                messageBuilder.append("*").append(section.title()).append("*\n");
            }
            
            for (ListRow row : section.rows()) {
                messageBuilder.append(String.format("%d. %s", optionNumber++, row.title()));
                if (row.description() != null) {
                    messageBuilder.append(" - ").append(row.description());
                }
                messageBuilder.append("\n");
            }
            messageBuilder.append("\n");
        }
        
        return sendTextMessage(to, messageBuilder.toString());
    }

    @Override
    public Mono<String> sendImageMessage(String to, String imageUrl, String caption) {
        return Mono.fromCallable(() -> {
            try {
                String toNumber = formatPhoneNumber(to);
                String fromNumberFormatted = formatPhoneNumber(fromNumber);

                var messageCreator = Message.creator(
                        new PhoneNumber(toNumber),
                        new PhoneNumber(fromNumberFormatted),
                        caption != null ? caption : ""
                );

                if (imageUrl != null) {
                    messageCreator.setMediaUrl(imageUrl);
                }

                Message twilioMessage = messageCreator.create();
                return twilioMessage.getSid();

            } catch (Exception e) {
                log.error("Failed to send WhatsApp image to {}: {}", to, e.getMessage(), e);
                throw new RuntimeException("Failed to send WhatsApp image", e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> sendVideoMessage(String to, String videoUrl, String caption) {
        return Mono.fromCallable(() -> {
            try {
                String toNumber = formatPhoneNumber(to);
                String fromNumberFormatted = formatPhoneNumber(fromNumber);

                var messageCreator = Message.creator(
                        new PhoneNumber(toNumber),
                        new PhoneNumber(fromNumberFormatted),
                        caption != null ? caption : ""
                );

                if (videoUrl != null) {
                    messageCreator.setMediaUrl(videoUrl);
                }

                Message twilioMessage = messageCreator.create();
                return twilioMessage.getSid();

            } catch (Exception e) {
                log.error("Failed to send WhatsApp video to {}: {}", to, e.getMessage(), e);
                throw new RuntimeException("Failed to send WhatsApp video", e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> sendDocumentMessage(String to, String documentUrl, String filename, String caption) {
        return Mono.fromCallable(() -> {
            try {
                String toNumber = formatPhoneNumber(to);
                String fromNumberFormatted = formatPhoneNumber(fromNumber);

                var messageCreator = Message.creator(
                        new PhoneNumber(toNumber),
                        new PhoneNumber(fromNumberFormatted),
                        caption != null ? caption : (filename != null ? filename : "Document")
                );

                if (documentUrl != null) {
                    messageCreator.setMediaUrl(documentUrl);
                }

                Message twilioMessage = messageCreator.create();
                return twilioMessage.getSid();

            } catch (Exception e) {
                log.error("Failed to send WhatsApp document to {}: {}", to, e.getMessage(), e);
                throw new RuntimeException("Failed to send WhatsApp document", e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> sendLocationMessage(String to, double latitude, double longitude, String name, String address) {
        // Twilio doesn't support location messages directly - send as text
        String locationText = String.format("📍 Location: %s\n%s\nCoordinates: %.6f, %.6f", 
                name != null ? name : "Location", 
                address != null ? address : "", 
                latitude, longitude);
        
        return sendTextMessage(to, locationText);
    }

    @Override
    public Mono<String> sendTemplateMessage(String to, String templateName, String languageCode, Map<String, String> parameters) {
        // Twilio doesn't support WhatsApp templates in the same way
        // This would need to be handled differently based on your template structure
        log.warn("Template messages not directly supported in Twilio. Falling back to text message.");
        
        String templateText = String.format("Template: %s (Language: %s)", templateName, languageCode);
        if (parameters != null && !parameters.isEmpty()) {
            templateText += "\nParameters: " + parameters.toString();
        }
        
        return sendTextMessage(to, templateText);
    }

    @Override
    public Mono<Void> processWebhook(WhatsAppWebhookRequest request) {
        // This implementation is for Business API format, not applicable to Twilio
        log.warn("Business API webhook format not supported in Twilio implementation");
        return Mono.empty();
    }

    @Override
    public Mono<Void> processTwilioWebhook(TwilioWhatsAppWebhookRequest request) {
        return Mono.fromRunnable(() -> {
            log.info("Processing Twilio WhatsApp webhook from: {}", request.getCleanFromNumber());
            
            // Store message for processing
            String cacheKey = "twilio_message:" + request.getMessageSid();
            redisTemplate.opsForValue().set(cacheKey, request, Duration.ofHours(24));
            
            // Here you would typically trigger your message processing logic
            // This could involve AI fact-checking, user consent checks, etc.
            
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public WhatsAppMessage parseIncomingMessage(Object webhookRequest) {
        if (webhookRequest instanceof TwilioWhatsAppWebhookRequest twilioRequest) {
            return WhatsAppMessage.builder()
                    .from(twilioRequest.getCleanFromNumber())
                    .to(twilioRequest.getCleanToNumber())
                    .messageId(twilioRequest.getMessageSid())
                    .type(determineMessageType(twilioRequest))
                    .content(twilioRequest.getMessageContent())
                    .mediaUrl(twilioRequest.getMediaUrl0())
                    .mediaType(twilioRequest.getMediaContentType0())
                    .timestamp(LocalDateTime.now())
                    .profileName(twilioRequest.getProfileName())
                    .build();
        }
        
        return null;
    }

    @Override
    public boolean validateWebhook(String signature, String payload) {
        try {
            String expectedSignature = computeTwilioSignature(payload);
            return expectedSignature.equals(signature);
        } catch (Exception e) {
            log.error("Error validating Twilio webhook signature: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getWebhookChallenge(String mode, String token, String challenge) {
        // Twilio doesn't use the same webhook verification as Business API
        return challenge;
    }

    @Override
    public Mono<Void> sendTypingIndicator(String to) {
        // Twilio doesn't support typing indicators for WhatsApp
        return Mono.empty();
    }

    @Override
    public Mono<Void> markMessageAsRead(String messageId) {
        // Twilio doesn't support read receipts for WhatsApp
        return Mono.empty();
    }

    @Override
    public Mono<MessageStatus> getMessageStatus(String messageId) {
        return Mono.fromCallable(() -> {
            try {
                Message message = Message.fetcher(messageId).fetch();
                return switch (message.getStatus().toString().toLowerCase()) {
                    case "sent" -> MessageStatus.SENT;
                    case "delivered" -> MessageStatus.DELIVERED;
                    case "read" -> MessageStatus.READ;
                    case "failed", "undelivered" -> MessageStatus.FAILED;
                    default -> MessageStatus.SENT;
                };
            } catch (Exception e) {
                log.error("Failed to get message status for {}: {}", messageId, e.getMessage());
                return MessageStatus.FAILED;
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> getMediaUrl(String mediaId) {
        // In Twilio, media URLs are provided directly in the webhook
        return Mono.just(mediaId);
    }

    @Override
    public Mono<byte[]> downloadMedia(String mediaUrl) {
        WebClient webClient = webClientBuilder.build();
        
        return webClient.get()
                .uri(mediaUrl)
                .headers(headers -> {
                    // Add Twilio basic auth for media URLs
                    if (mediaUrl.contains("api.twilio.com")) {
                        String credentials = Base64.getEncoder().encodeToString(
                                (accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));
                        headers.set("Authorization", "Basic " + credentials);
                    }
                })
                .retrieve()
                .bodyToMono(byte[].class)
                .timeout(Duration.ofSeconds(30));
    }

    @Override
    public Provider getProvider() {
        return Provider.TWILIO;
    }

    // Helper methods

    private String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null) return null;
        
        if (phoneNumber.startsWith("whatsapp:")) {
            return phoneNumber;
        }
        
        return "whatsapp:" + phoneNumber;
    }

    private WhatsAppMessage.MessageType determineMessageType(TwilioWhatsAppWebhookRequest request) {
        if (request.hasMedia()) {
            String mediaType = request.getMediaContentType0();
            if (mediaType != null) {
                if (mediaType.startsWith("image/")) {
                    return WhatsAppMessage.MessageType.IMAGE;
                } else if (mediaType.startsWith("video/")) {
                    return WhatsAppMessage.MessageType.VIDEO;
                } else if (mediaType.startsWith("audio/")) {
                    return WhatsAppMessage.MessageType.AUDIO;
                } else {
                    return WhatsAppMessage.MessageType.DOCUMENT;
                }
            }
        }
        
        if (request.isButtonResponse() || request.isListResponse()) {
            return WhatsAppMessage.MessageType.INTERACTIVE;
        }
        
        return WhatsAppMessage.MessageType.TEXT;
    }

    private String computeTwilioSignature(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        SecretKeySpec secretKeySpec = new SecretKeySpec(authToken.getBytes(StandardCharsets.UTF_8), "HmacSHA1");
        mac.init(secretKeySpec);
        
        byte[] digest = mac.doFinal((webhookUrl + payload).getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(digest);
    }
}