package com.template.core.service.whatsapp;

import com.template.core.annotation.RateLimited;
import com.template.core.dto.whatsapp.WhatsAppMessage;
import com.template.core.dto.whatsapp.WhatsAppMessageResponse;
import com.template.core.dto.whatsapp.WhatsAppWebhookRequest;
import com.template.core.dto.whatsapp.TwilioWhatsAppWebhookRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * WhatsApp Business API service implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "whatsapp.business-api", name = "enabled", havingValue = "true", matchIfMissing = false)
public class BusinessApiWhatsAppService implements WhatsAppService {

    private final WebClient.Builder webClientBuilder;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${whatsapp.business-api.base-url:https://graph.facebook.com/v18.0}")
    private String baseUrl;

    @Value("${whatsapp.business-api.phone-number-id}")
    private String phoneNumberId;

    @Value("${whatsapp.business-api.access-token}")
    private String accessToken;

    @Value("${whatsapp.business-api.app-secret}")
    private String appSecret;

    @Value("${whatsapp.business-api.verify-token}")
    private String verifyToken;

    @Override
    @RateLimited(value = 1000, window = 1, timeUnit = TimeUnit.HOURS)
    public Mono<String> sendTextMessage(String to, String message) {
        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("text")
                .text(WhatsAppMessageResponse.TextMessage.builder()
                        .previewUrl(false)
                        .body(message)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    @RateLimited(value = 500, window = 1, timeUnit = TimeUnit.HOURS)
    public Mono<String> sendButtonMessage(String to, String message, List<QuickReplyButton> buttons) {
        List<WhatsAppMessageResponse.ButtonComponent> buttonComponents = buttons.stream()
                .map(button -> WhatsAppMessageResponse.ButtonComponent.builder()
                        .type("reply")
                        .reply(WhatsAppMessageResponse.ReplyComponent.builder()
                                .id(button.id())
                                .title(button.title())
                                .build())
                        .build())
                .toList();

        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("interactive")
                .interactive(WhatsAppMessageResponse.InteractiveMessage.builder()
                        .type("button")
                        .body(WhatsAppMessageResponse.BodyComponent.builder()
                                .text(message)
                                .build())
                        .action(WhatsAppMessageResponse.ActionComponent.builder()
                                .buttons(buttonComponents)
                                .build())
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    @RateLimited(value = 500, window = 1, timeUnit = TimeUnit.HOURS)
    public Mono<String> sendListMessage(String to, String message, String buttonText, List<ListSection> sections) {
        List<WhatsAppMessageResponse.SectionComponent> sectionComponents = sections.stream()
                .map(section -> WhatsAppMessageResponse.SectionComponent.builder()
                        .title(section.title())
                        .rows(section.rows().stream()
                                .map(row -> WhatsAppMessageResponse.RowComponent.builder()
                                        .id(row.id())
                                        .title(row.title())
                                        .description(row.description())
                                        .build())
                                .toList())
                        .build())
                .toList();

        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("interactive")
                .interactive(WhatsAppMessageResponse.InteractiveMessage.builder()
                        .type("list")
                        .body(WhatsAppMessageResponse.BodyComponent.builder()
                                .text(message)
                                .build())
                        .action(WhatsAppMessageResponse.ActionComponent.builder()
                                .buttonText(buttonText)
                                .sections(sectionComponents)
                                .build())
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<String> sendImageMessage(String to, String imageUrl, String caption) {
        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("image")
                .image(WhatsAppMessageResponse.ImageMessage.builder()
                        .link(imageUrl)
                        .caption(caption)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<String> sendVideoMessage(String to, String videoUrl, String caption) {
        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("video")
                .video(WhatsAppMessageResponse.VideoMessage.builder()
                        .link(videoUrl)
                        .caption(caption)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<String> sendDocumentMessage(String to, String documentUrl, String filename, String caption) {
        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("document")
                .document(WhatsAppMessageResponse.DocumentMessage.builder()
                        .link(documentUrl)
                        .filename(filename)
                        .caption(caption)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<String> sendLocationMessage(String to, double latitude, double longitude, String name, String address) {
        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("location")
                .location(WhatsAppMessageResponse.LocationMessage.builder()
                        .latitude(latitude)
                        .longitude(longitude)
                        .name(name)
                        .address(address)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<String> sendTemplateMessage(String to, String templateName, String languageCode, Map<String, String> parameters) {
        List<WhatsAppMessageResponse.ComponentMessage> components = List.of(
                WhatsAppMessageResponse.ComponentMessage.builder()
                        .type("body")
                        .parameters(parameters.entrySet().stream()
                                .map(entry -> WhatsAppMessageResponse.ParameterComponent.builder()
                                        .type("text")
                                        .text(entry.getValue())
                                        .build())
                                .toList())
                        .build()
        );

        WhatsAppMessageResponse request = WhatsAppMessageResponse.builder()
                .messagingProduct("whatsapp")
                .recipientType("individual")
                .to(to)
                .type("template")
                .template(WhatsAppMessageResponse.TemplateMessage.builder()
                        .name(templateName)
                        .language(WhatsAppMessageResponse.LanguageComponent.builder()
                                .code(languageCode)
                                .build())
                        .components(components)
                        .build())
                .build();

        return sendMessage(request);
    }

    @Override
    public Mono<Void> processWebhook(WhatsAppWebhookRequest request) {
        if (request.getEntry() == null || request.getEntry().isEmpty()) {
            return Mono.empty();
        }

        return Flux.fromIterable(request.getEntry())
                .flatMap(entry -> Flux.fromIterable(entry.getChanges()))
                .filter(change -> "messages".equals(change.getField()))
                .flatMap(change -> {
                    var value = change.getValue();
                    if (value.getMessages() != null && !value.getMessages().isEmpty()) {
                        return Flux.fromIterable(value.getMessages());
                    }
                    return Flux.empty();
                })
                .flatMap(this::processIncomingMessage)
                .then();
    }

    @Override
    public Mono<Void> processTwilioWebhook(TwilioWhatsAppWebhookRequest request) {
        // This implementation is for Business API, not Twilio
        log.warn("Twilio webhook format not supported in Business API implementation");
        return Mono.empty();
    }

    @Override
    public WhatsAppMessage parseIncomingMessage(Object webhookRequest) {
        if (webhookRequest instanceof WhatsAppWebhookRequest.Message message) {
            return WhatsAppMessage.builder()
                    .from(message.getFrom())
                    .messageId(message.getId())
                    .type(parseMessageType(message))
                    .content(extractMessageContent(message))
                    .caption(extractCaption(message))
                    .mediaUrl(extractMediaId(message))
                    .timestamp(parseTimestamp(message.getTimestamp()))
                    .isForwarded(message.getContext() != null && message.getContext().isForwarded())
                    .build();
        }
        
        return null;
    }

    @Override
    public boolean validateWebhook(String signature, String payload) {
        try {
            String expectedSignature = computeSignature(payload);
            return ("sha256=" + expectedSignature).equals(signature);
        } catch (Exception e) {
            log.error("Error validating webhook signature: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getWebhookChallenge(String mode, String token, String challenge) {
        if ("subscribe".equals(mode) && verifyToken.equals(token)) {
            return challenge;
        }
        return null;
    }

    @Override
    public Mono<Void> sendTypingIndicator(String to) {
        // Business API doesn't support typing indicators
        return Mono.empty();
    }

    @Override
    public Mono<Void> markMessageAsRead(String messageId) {
        WebClient webClient = createWebClient();
        
        Map<String, Object> request = Map.of(
                "messaging_product", "whatsapp",
                "status", "read",
                "message_id", messageId
        );

        return webClient.post()
                .uri("/{phoneNumberId}/messages", phoneNumberId)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .doOnSuccess(response -> log.debug("Message marked as read: {}", messageId))
                .then();
    }

    @Override
    public Mono<MessageStatus> getMessageStatus(String messageId) {
        // Business API doesn't provide a direct way to get message status
        // Status updates come through webhooks
        return Mono.just(MessageStatus.SENT);
    }

    @Override
    public Mono<String> getMediaUrl(String mediaId) {
        WebClient webClient = createWebClient();
        
        return webClient.get()
                .uri("/{mediaId}", mediaId)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> (String) response.get("url"));
    }

    @Override
    public Mono<byte[]> downloadMedia(String mediaUrl) {
        WebClient webClient = createWebClient();
        
        return webClient.get()
                .uri(mediaUrl)
                .retrieve()
                .bodyToMono(byte[].class)
                .timeout(Duration.ofSeconds(30));
    }

    @Override
    public Provider getProvider() {
        return Provider.BUSINESS_API;
    }

    // Helper methods

    private Mono<String> sendMessage(WhatsAppMessageResponse request) {
        WebClient webClient = createWebClient();

        return webClient.post()
                .uri("/{phoneNumberId}/messages", phoneNumberId)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    Map<String, Object> messages = (Map<String, Object>) response.get("messages");
                    if (messages != null && !messages.isEmpty()) {
                        return (String) ((Map<String, Object>) ((List<?>) messages.get("messages")).get(0)).get("id");
                    }
                    return "unknown";
                })
                .doOnSuccess(messageId -> log.debug("Message sent successfully with ID: {}", messageId))
                .doOnError(error -> log.error("Failed to send WhatsApp message: {}", error.getMessage()));
    }

    private WebClient createWebClient() {
        return webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    private Mono<Void> processIncomingMessage(WhatsAppWebhookRequest.Message message) {
        return Mono.fromRunnable(() -> {
            log.info("Processing Business API WhatsApp message from: {}", message.getFrom());
            
            // Store message for processing
            String cacheKey = "business_message:" + message.getId();
            redisTemplate.opsForValue().set(cacheKey, message, Duration.ofHours(24));
            
            // Here you would typically trigger your message processing logic
            
        });
    }

    private WhatsAppMessage.MessageType parseMessageType(WhatsAppWebhookRequest.Message message) {
        return switch (message.getType()) {
            case "text" -> WhatsAppMessage.MessageType.TEXT;
            case "image" -> WhatsAppMessage.MessageType.IMAGE;
            case "video" -> WhatsAppMessage.MessageType.VIDEO;
            case "audio" -> WhatsAppMessage.MessageType.AUDIO;
            case "document" -> WhatsAppMessage.MessageType.DOCUMENT;
            case "location" -> WhatsAppMessage.MessageType.LOCATION;
            case "interactive" -> WhatsAppMessage.MessageType.INTERACTIVE;
            default -> WhatsAppMessage.MessageType.TEXT;
        };
    }

    private String extractMessageContent(WhatsAppWebhookRequest.Message message) {
        if (message.getText() != null) {
            return message.getText().getBody();
        } else if (message.getInteractive() != null) {
            var interactive = message.getInteractive();
            if (interactive.getButtonReply() != null) {
                return interactive.getButtonReply().getTitle();
            } else if (interactive.getListReply() != null) {
                return interactive.getListReply().getTitle();
            }
        }
        return null;
    }

    private String extractCaption(WhatsAppWebhookRequest.Message message) {
        if (message.getImage() != null) {
            return message.getImage().getCaption();
        } else if (message.getVideo() != null) {
            return message.getVideo().getCaption();
        } else if (message.getDocument() != null) {
            return message.getDocument().getCaption();
        }
        return null;
    }

    private String extractMediaId(WhatsAppWebhookRequest.Message message) {
        if (message.getImage() != null) {
            return message.getImage().getId();
        } else if (message.getVideo() != null) {
            return message.getVideo().getId();
        } else if (message.getAudio() != null) {
            return message.getAudio().getId();
        } else if (message.getDocument() != null) {
            return message.getDocument().getId();
        }
        return null;
    }

    private LocalDateTime parseTimestamp(String timestamp) {
        try {
            return LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong(timestamp)), ZoneOffset.UTC);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    private String computeSignature(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(appSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKeySpec);
        
        byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : digest) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}