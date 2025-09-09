package com.template.core.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SummaryResponse {
    
    private String originalText;
    
    private String summary;
    
    private Double compressionRatio;
    
    private Integer originalTokens;
    
    private Integer summaryTokens;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class SummaryOptions {
    
    private Integer maxLength;
    
    private String style; // bullet-points, paragraph, executive
    
    private String tone; // formal, casual, technical
}