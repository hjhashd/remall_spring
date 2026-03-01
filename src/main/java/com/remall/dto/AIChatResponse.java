package com.remall.dto;

import lombok.Data;
import java.util.List;

@Data
public class AIChatResponse {
    private String sessionId;
    private String reply;
    private List<ProductRecommendation> recommendations;

    @Data
    public static class ProductRecommendation {
        private Long productId;
        private String name;
        private Double price;
        private String reason;
    }
}
