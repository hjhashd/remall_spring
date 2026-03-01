package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.remall.dto.AIChatMessageDto;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "ai_chat_session", autoResultMap = true)
public class AIChatSession {

    @TableId(value = "session_id", type = IdType.INPUT)
    private String sessionId;

    private Long userId;

    private String title;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<AIChatMessageDto> messages;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
