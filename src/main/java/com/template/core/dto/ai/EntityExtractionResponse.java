package com.template.core.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntityExtractionResponse {
    
    private String text;
    
    private List<Entity> entities;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Entity {
        
        private String text;
        
        private String type; // PERSON, ORGANIZATION, LOCATION, DATE, OTHER
        
        private Double confidence;
        
        private Integer startPosition;
        
        private Integer endPosition;
    }
}