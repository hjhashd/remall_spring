package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.dto.ChatMessageDTO;
import com.remall.entity.ChatMessage;
import com.remall.entity.UserChat;
import com.remall.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 聊天相关 HTTP 接口
 * WebSocket 实时消息由 ChatWebSocketHandler 处理
 */
@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 获取当前用户的会话列表
     */
    @GetMapping("/sessions")
    public Result<List<Map<String, Object>>> getChatList() {
        Long userId = UserContext.getUserId();
        return Result.success(chatService.getChatList(userId));
    }

    /**
     * 获取或创建与某用户的会话（进入聊天前调用）
     */
    @PostMapping("/session/open")
    public Result<UserChat> openChat(@RequestParam Long targetUserId) {
        Long myUserId = UserContext.getUserId();
        if (myUserId.equals(targetUserId)) {
            return Result.failed("不能与自己聊天");
        }
        UserChat chat = chatService.getOrCreateChat(myUserId, targetUserId);
        return Result.success(chat);
    }

    /**
     * 获取会话历史消息
     */
    @GetMapping("/session/{chatId}/messages")
    public Result<List<ChatMessage>> getMessages(@PathVariable Long chatId) {
        Long myUserId = UserContext.getUserId();
        List<ChatMessage> messages = chatService.getMessages(chatId, myUserId);
        return Result.success(messages);
    }

    /**
     * 发送消息（HTTP 降级，主要通过 WebSocket 发送）
     */
    @PostMapping("/session/{chatId}/send")
    public Result<ChatMessage> sendMessage(@PathVariable Long chatId, @RequestBody ChatMessageDTO dto) {
        Long senderId = UserContext.getUserId();
        ChatMessage msg = chatService.sendMessage(chatId, senderId, dto.getContent(), dto.getMessageType(),
                dto.getAttachmentUrl());
        return Result.success(msg);
    }

    /**
     * 标记会话已读
     */
    @PostMapping("/session/{chatId}/read")
    public Result<Void> markRead(@PathVariable Long chatId) {
        Long myUserId = UserContext.getUserId();
        chatService.markChatAsRead(chatId, myUserId);
        return Result.success();
    }

    /**
     * 获取总未读消息数（供 Navbar 徽标使用）
     */
    @GetMapping("/unread/count")
    public Result<Map<String, Integer>> getUnreadCount() {
        Long userId = UserContext.getUserId();
        int count = chatService.getTotalUnread(userId);
        return Result.success(Map.of("count", count));
    }
}
