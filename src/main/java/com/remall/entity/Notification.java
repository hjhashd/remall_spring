package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notifications")
public class Notification {
    @TableId(value = "notification_id", type = IdType.AUTO)
    private Long notificationId;

    private Integer userId;

    private String type;

    private String title;

    private String content;

    // extra data can be a string mapping to json
    private String extraData;

    private Boolean isRead;

    private LocalDateTime readAt;

    private LocalDateTime createdAt;
}
