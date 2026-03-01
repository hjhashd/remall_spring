package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reviews")
public class Review {
    @TableId(value = "review_id", type = IdType.AUTO)
    private Integer reviewId;

    private Integer parentId;

    private Integer replyType;

    private String orderId;

    private Integer orderItemId;

    private Integer userId;

    private Integer sellerId;

    private Integer productId;

    private Integer rating;

    private String content;

    private String images;

    private Boolean isAnonymous;

    private Integer status;

    private String sellerReply;

    private LocalDateTime sellerReplyAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
