package com.remall.dto;

import lombok.Data;
import java.util.List;

@Data
public class AIChatRequest {
    private String message;
    private String sessionId;
    private ChatContext context;

    @Data
    public static class ChatContext {
        private Long currentProductId;
        private Long currentCategoryId;
        private List<String> userHistory;
    }
}
