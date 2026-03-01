package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.dto.AIChatRequest;
import com.remall.dto.AIChatResponse;
import com.remall.entity.AIChatSession;

public interface AIAssistantService extends IService<AIChatSession> {
    AIChatResponse chat(Long userId, AIChatRequest request);

    void streamChat(Long userId, String sessionId, String message,
            java.util.function.Consumer<String> onChunk,
            java.util.function.Consumer<AIChatResponse> onComplete,
            java.util.function.Consumer<Throwable> onError);

    String generateSessionTitle(String firstMessage);
}
