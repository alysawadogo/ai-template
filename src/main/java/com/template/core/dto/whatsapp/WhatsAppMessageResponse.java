package com.template.core.dto.whatsapp;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * WhatsApp Business API send message request structure
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WhatsAppMessageResponse {
    
    @JsonProperty("messaging_product")
    private String messagingProduct = "whatsapp";
    
    @JsonProperty("recipient_type")
    private String recipientType = "individual";
    
    private String to;
    private String type;
    private TextMessage text;
    private ImageMessage image;
    private VideoMessage video;
    private AudioMessage audio;
    private DocumentMessage document;
    private LocationMessage location;
    private InteractiveMessage interactive;
    private TemplateMessage template;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TextMessage {
        @JsonProperty("preview_url")
        private Boolean previewUrl;
        private String body;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ImageMessage {
        private String id;
        private String link;
        private String caption;
        private String filename;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class VideoMessage {
        private String id;
        private String link;
        private String caption;
        private String filename;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AudioMessage {
        private String id;
        private String link;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DocumentMessage {
        private String id;
        private String link;
        private String caption;
        private String filename;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LocationMessage {
        private Double latitude;
        private Double longitude;
        private String name;
        private String address;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InteractiveMessage {
        private String type;
        private HeaderComponent header;
        private BodyComponent body;
        private FooterComponent footer;
        private ActionComponent action;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HeaderComponent {
        private String type;
        private String text;
        private ImageMessage image;
        private VideoMessage video;
        private DocumentMessage document;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BodyComponent {
        private String text;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FooterComponent {
        private String text;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ActionComponent {
        private List<ButtonComponent> buttons;
        private List<SectionComponent> sections;
        @JsonProperty("button")
        private String buttonText;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ButtonComponent {
        private String type = "reply";
        private ReplyComponent reply;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReplyComponent {
        private String id;
        private String title;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SectionComponent {
        private String title;
        private List<RowComponent> rows;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RowComponent {
        private String id;
        private String title;
        private String description;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TemplateMessage {
        private String name;
        private LanguageComponent language;
        private List<ComponentMessage> components;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LanguageComponent {
        private String code;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ComponentMessage {
        private String type;
        private List<ParameterComponent> parameters;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ParameterComponent {
        private String type;
        private String text;
        private ImageMessage image;
        private VideoMessage video;
        private DocumentMessage document;
    }
}