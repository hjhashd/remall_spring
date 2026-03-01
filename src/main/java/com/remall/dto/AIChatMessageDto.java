package com.remall.dto;

import lombok.Data;

import java.util.List;

@Data
public class AIChatMessageDto {
    private String role;
    private String text;
    private List<AIChatResponse.ProductRecommendation> recommendations;
}
