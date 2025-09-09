package com.template.core.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SentimentResponse {
    
    private String text;
    
    private String sentiment; // POSITIVE, NEGATIVE, NEUTRAL
    
    private Double confidence;
    
    private Double positiveScore;
    
    private Double negativeScore;
    
    private Double neutralScore;
}