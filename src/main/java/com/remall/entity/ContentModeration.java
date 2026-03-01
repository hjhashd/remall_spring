package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_moderations")
public class ContentModeration {
    @TableId(value = "moderation_id", type = IdType.AUTO)
    private Long moderationId;

    private String contentType;

    private Integer contentId;

    private String content;

    private Integer status;

    private String reason;

    private Integer moderatorId;

    // AI result can be stored as a string or a custom type handler mapping
    private String aiResult;

    private LocalDateTime createdAt;

    private LocalDateTime processedAt;

    private LocalDateTime updatedAt;
}
