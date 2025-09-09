package com.template.core.dto.ai;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {
    
    @NotBlank(message = "Message cannot be empty")
    private String message;
    
    private String systemPrompt;
    
    private Double temperature;
    
    private Integer maxTokens;
    
    private String model;
    
    private Map<String, Object> parameters;
    
    private boolean stream = false;
    
    private boolean useMemory = false;
}