package com.remall.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.remall.entity.ChatMessage;
import com.remall.service.ChatService;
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
 * WebSocket 聊天核心处理器
 * 协议格式: { "event": "message|typing|read", "data": { ... } }
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatService chatService;
    private final ObjectMapper objectMapper;

    /** 在线用户 Map: userId -> WebSocketSession */
    private static final ConcurrentHashMap<Long, WebSocketSession> onlineSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = getUserId(session);
        if (userId != null) {
            onlineSessions.put(userId, session);
            log.info("WebSocket 连接建立: userId={}, sessionId={}", userId, session.getId());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long senderId = getUserId(session);
        if (senderId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        JsonNode payload = objectMapper.readTree(message.getPayload());
        String event = payload.path("event").asText();
        JsonNode data = payload.path("data");

        switch (event) {
            case "message" -> handleMessage(senderId, data);
            case "typing" -> handleTyping(senderId, data);
            case "read" -> handleRead(senderId, data);
            default -> log.warn("未知 WebSocket 事件: {}", event);
        }
    }

    /**
     * 处理聊天消息
     */
    private void handleMessage(Long senderId, JsonNode data) throws IOException {
        long chatId = data.path("chatId").asLong();
        String content = data.path("content").asText();
        int messageType = data.path("messageType").asInt(0);
        String attachmentUrl = data.path("attachmentUrl").asText(null);

        // 持久化消息，并更新会话最后消息和对方未读数
        ChatMessage savedMsg = chatService.sendMessage(chatId, senderId, content, messageType, attachmentUrl);

        // 前端在 data 里携带接收者 ID 进行实时推送
        Long receiverId = data.path("receiverId").asLong(0L);
        if (receiverId != 0L) {
            pushToUser(receiverId, buildMessagePayload(savedMsg));
        }

        // 同时回执给发送方（用于同步服务端生成的消息ID和时间戳）
        pushToUser(senderId, buildMessagePayload(savedMsg));
    }

    /**
     * 处理正在输入状态（不持久化）
     */
    private void handleTyping(Long senderId, JsonNode data) throws IOException {
        Long receiverId = data.path("receiverId").asLong(0L);
        if (receiverId != 0L) {
            String typingPayload = objectMapper.writeValueAsString(Map.of(
                    "event", "typing",
                    "data", Map.of("senderId", senderId)));
            pushToUser(receiverId, typingPayload);
        }
    }

    /**
     * 处理已读事件
     */
    private void handleRead(Long myUserId, JsonNode data) {
        long chatId = data.path("chatId").asLong();
        chatService.markChatAsRead(chatId, myUserId);
        log.debug("用户 {} 标记会话 {} 已读", myUserId, chatId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = getUserId(session);
        if (userId != null) {
            onlineSessions.remove(userId);
            log.info("WebSocket 连接关闭: userId={}", userId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket 传输错误: sessionId={}", session.getId(), exception);
    }

    // ==================== 工具方法 ====================

    private Long getUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId instanceof Long)
            return (Long) userId;
        if (userId instanceof Number)
            return ((Number) userId).longValue();
        return null;
    }

    public void pushMessage(Long userId, ChatMessage msg) {
        pushToUser(userId, buildMessagePayload(msg));
    }

    private void pushToUser(Long userId, String payload) {
        WebSocketSession targetSession = onlineSessions.get(userId);
        if (targetSession != null && targetSession.isOpen()) {
            try {
                targetSession.sendMessage(new TextMessage(payload));
            } catch (IOException e) {
                log.error("推送消息失败: userId={}", userId, e);
            }
        }
    }

    private String buildMessagePayload(ChatMessage msg) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "event", "message",
                    "data", Map.of(
                            "messageId", msg.getMessageId(),
                            "chatId", msg.getChatId(),
                            "senderId", msg.getSenderId(),
                            "content", msg.getContent(),
                            "messageType", msg.getMessageType(),
                            "attachmentUrl", msg.getAttachmentUrl() != null ? msg.getAttachmentUrl() : "",
                            "isRead", msg.getIsRead(),
                            "createdAt", msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : "")));
        } catch (Exception e) {
            log.error("构建消息载荷失败", e);
            return "{}";
        }
    }

    /**
     * 检查用户是否在线（供其他服务使用）
     */
    public static boolean isOnline(Long userId) {
        WebSocketSession s = onlineSessions.get(userId);
        return s != null && s.isOpen();
    }
}
