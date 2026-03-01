package com.remall.service;

import com.remall.dto.AIChatMessageDto;
import com.remall.entity.AIReviewSummary;

import java.util.List;

public interface GoogleGeminiService {
    String generateReviewSummary(String productName, String reviewsJson);

    String generateChatResponse(List<AIChatMessageDto> messages, String systemPrompt);

    void streamChatResponse(List<AIChatMessageDto> messages, String systemPrompt,
            java.util.function.Consumer<String> onChunk,
            Runnable onComplete,
            java.util.function.Consumer<Throwable> onError);
}
