package com.template.core.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

// Collection of AI response DTOs

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class TranslationResponse {
    
    private String originalText;
    
    private String translatedText;
    
    private String targetLanguage;
    
    private String sourceLanguage;
    
    private Double confidence;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class GenerationRequest {
    
    private String prompt;
    
    private Map<String, Object> parameters;
    
    private Integer maxTokens;
    
    private Double temperature;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class GenerationResponse {
    
    private String prompt;
    
    private String generatedText;
    
    private Map<String, Object> parameters;
    
    private Integer tokens;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class AnswerResponse {
    
    private String question;
    
    private String answer;
    
    private String context;
    
    private Double confidence;
    
    private List<String> sources;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class ClassificationResponse {
    
    private String text;
    
    private String category;
    
    private List<String> categories;
    
    private Double confidence;
    
    private Map<String, Double> scores;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class FactCheckResponse {
    
    private String claim;
    
    private String verdict; // TRUE, FALSE, PARTIALLY_TRUE, UNVERIFIABLE
    
    private String explanation;
    
    private Double confidence;
    
    private List<String> sources;
    
    private Map<String, Object> metadata;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class ModerationResponse {
    
    private String content;
    
    private Boolean safe;
    
    private List<String> issues;
    
    private Map<String, Double> scores;
    
    private String reason;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class SummaryOptions {
    
    private Integer maxLength;
    
    private String style; // bullet-points, paragraph, executive
    
    private String tone; // formal, casual, technical
    
    private Boolean preserveStructure;
}