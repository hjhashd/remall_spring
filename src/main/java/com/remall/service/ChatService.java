package com.remall.service;

import com.remall.entity.ChatMessage;
import com.remall.entity.UserChat;

import java.util.List;
import java.util.Map;

public interface ChatService {

    /**
     * 获取当前用户的聊天会话列表
     */
    List<Map<String, Object>> getChatList(Long userId);

    /**
     * 获取或创建与某用户的会话
     */
    UserChat getOrCreateChat(Long myUserId, Long otherUserId);

    /**
     * 获取历史消息
     */
    List<ChatMessage> getMessages(Long chatId, Long myUserId);

    /**
     * 发送消息（HTTP 接口），用于不在线时的消息发送
     */
    ChatMessage sendMessage(Long chatId, Long senderId, String content, Integer messageType, String attachmentUrl);

    /**
     * 标记会话已读（清零我的未读数）
     */
    void markChatAsRead(Long chatId, Long myUserId);

    /**
     * 获取总未读数
     */
    int getTotalUnread(Long userId);
}
