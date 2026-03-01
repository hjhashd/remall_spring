package com.remall.service.impl;

import com.remall.entity.ChatMessage;
import com.remall.entity.UserChat;
import com.remall.mapper.ChatMessageMapper;
import com.remall.mapper.UserChatMapper;
import com.remall.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final UserChatMapper userChatMapper;
    private final ChatMessageMapper chatMessageMapper;

    @Override
    public List<Map<String, Object>> getChatList(Long userId) {
        return userChatMapper.selectChatListByUserId(userId);
    }

    @Override
    @Transactional
    public UserChat getOrCreateChat(Long myUserId, Long otherUserId) {
        // 尝试找到已有会话
        UserChat chat = userChatMapper.selectByTwoUsers(myUserId, otherUserId);
        if (chat != null) {
            return chat;
        }
        // 不存在则创建新会话，始终保证 user1_id < user2_id 以配合 UNIQUE KEY
        UserChat newChat = new UserChat();
        if (myUserId < otherUserId) {
            newChat.setUser1Id(myUserId);
            newChat.setUser2Id(otherUserId);
        } else {
            newChat.setUser1Id(otherUserId);
            newChat.setUser2Id(myUserId);
        }
        newChat.setUser1Unread(0);
        newChat.setUser2Unread(0);
        newChat.setStatus(0);
        userChatMapper.insert(newChat);
        return newChat;
    }

    @Override
    public List<ChatMessage> getMessages(Long chatId, Long myUserId) {
        return chatMessageMapper.selectByChatId(chatId);
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Long chatId, Long senderId, String content, Integer messageType,
            String attachmentUrl) {
        // 1. 保存消息
        ChatMessage msg = new ChatMessage();
        msg.setChatId(chatId);
        msg.setSenderId(senderId);
        msg.setContent(content);
        msg.setMessageType(messageType != null ? messageType : 0);
        msg.setAttachmentUrl(attachmentUrl);
        msg.setIsRead(0);
        chatMessageMapper.insert(msg);

        // 2. 更新会话的最后消息和对方未读数
        UserChat chat = userChatMapper.selectById(chatId);
        if (chat != null) {
            chat.setLastMessage(content);
            chat.setLastMessageAt(LocalDateTime.now());
            // 区分谁是 user1 谁是 user2，给对方的未读数 +1
            if (senderId.equals(chat.getUser1Id())) {
                chat.setUser2Unread(chat.getUser2Unread() + 1);
            } else {
                chat.setUser1Unread(chat.getUser1Unread() + 1);
            }
            userChatMapper.updateById(chat);
        }
        return msg;
    }

    @Override
    @Transactional
    public void markChatAsRead(Long chatId, Long myUserId) {
        // 清零我的未读计数
        UserChat chat = userChatMapper.selectById(chatId);
        if (chat == null)
            return;

        if (myUserId.equals(chat.getUser1Id())) {
            chat.setUser1Unread(0);
        } else if (myUserId.equals(chat.getUser2Id())) {
            chat.setUser2Unread(0);
        }
        userChatMapper.updateById(chat);

        // 标记消息已读
        chatMessageMapper.markAsRead(chatId, myUserId);
    }

    @Override
    public int getTotalUnread(Long userId) {
        List<Map<String, Object>> list = userChatMapper.selectChatListByUserId(userId);
        return list.stream()
                .mapToInt(m -> {
                    Object val = m.get("my_unread");
                    return val != null ? ((Number) val).intValue() : 0;
                })
                .sum();
    }
}
