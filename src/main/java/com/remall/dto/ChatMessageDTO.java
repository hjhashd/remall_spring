package com.remall.dto;

import lombok.Data;

/**
 * 聊天消息 DTO - 用于 HTTP 接口接收前端参数
 */
@Data
public class ChatMessageDTO {
    /** 接收者用户ID（新建会话时使用） */
    private Long receiverId;

    /** 消息内容 */
    private String content;

    /** 消息类型：0-文本，1-图片，2-商品卡片 */
    private Integer messageType;

    /** 附件URL（图片或商品卡片时使用） */
    private String attachmentUrl;
}
