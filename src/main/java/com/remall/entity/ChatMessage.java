package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天消息实体
 */
@Data
@TableName("chat_messages")
public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "message_id", type = IdType.AUTO)
    private Long messageId;

    private Long chatId;

    private Long senderId;

    private String content;

    /** 消息类型：0-文本，1-图片，2-商品卡片 */
    private Integer messageType;

    private String attachmentUrl;

    /** 是否已读：0-否，1-是 */
    private Integer isRead;

    private LocalDateTime readAt;

    private LocalDateTime createdAt;
}
