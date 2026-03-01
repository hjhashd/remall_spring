package com.remall.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.remall.service.AIAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI Assistant WebSocket Handler for streaming responses
 * URL: /ws/ai-chat?token=JWT
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AIAssistantWebSocketHandler extends TextWebSocketHandler {

    private final AIAssistantService aiAssistantService;
    private final ObjectMapper objectMapper;

    /** Online sessions: userId -> WebSocketSession */
    private static final ConcurrentHashMap<Long, WebSocketSession> aiSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = getUserId(session);
        if (userId != null) {
            aiSessions.put(userId, session);
            log.info("AI WebSocket established: userId={}, sessionId={}", userId, session.getId());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long userId = getUserId(session);
        if (userId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        JsonNode payload;
        try {
            payload = objectMapper.readTree(message.getPayload());
        } catch (Exception e) {
            log.warn("Invalid JSON received on AI WS: {}", message.getPayload());
            return;
        }

        String event = payload.path("event").asText();
        JsonNode data = payload.path("data");

        if ("chat".equals(event)) {
            String sessionId = data.path("sessionId").asText(null);
            String userMessage = data.path("message").asText();

            // Start streaming
            aiAssistantService.streamChat(userId, sessionId, userMessage,
                    chunk -> {
                        try {
                            String chunkPayload = objectMapper.writeValueAsString(Map.of(
                                    "event", "chunk",
                                    "data", Map.of("text", chunk)));
                            pushToSession(session, chunkPayload);
                        } catch (IOException e) {
                            log.error("Failed to send chunk", e);
                        }
                    },
                    response -> {
                        try {
                            String completePayload = objectMapper.writeValueAsString(Map.of(
                                    "event", "complete",
                                    "data", response));
                            pushToSession(session, completePayload);
                        } catch (IOException e) {
                            log.error("Failed to send complete message", e);
                        }
                    },
                    error -> {
                        log.error("AI Streaming error", error);
                        try {
                            String errorPayload = objectMapper.writeValueAsString(Map.of(
                                    "event", "error",
                                    "data", Map.of("message",
                                            error.getMessage() != null ? error.getMessage() : "Unknown error")));
                            pushToSession(session, errorPayload);
                        } catch (IOException e) {
                            log.error("Failed to send error message", e);
                        }
                    });
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = getUserId(session);
        if (userId != null) {
            aiSessions.remove(userId);
            log.info("AI WebSocket closed: userId={}", userId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("AI WebSocket error: sessionId={}", session.getId(), exception);
    }

    private Long getUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId instanceof Long)
            return (Long) userId;
        if (userId instanceof Number)
            return ((Number) userId).longValue();
        return null;
    }

    private void pushToSession(WebSocketSession session, String payload) throws IOException {
        if (session.isOpen()) {
            synchronized (session) { // Prevents concurrent send issues
                session.sendMessage(new TextMessage(payload));
            }
        }
    }
}
