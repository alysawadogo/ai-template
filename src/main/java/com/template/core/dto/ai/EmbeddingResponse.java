package com.template.core.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingResponse {
    
    private String text;
    
    private float[] embedding;
    
    private Integer dimensions;
    
    private String model;
    
    private Integer tokens;
}