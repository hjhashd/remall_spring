package com.remall.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReviewVO {
    private Integer reviewId;
    private Integer parentId;
    private Integer replyType;
    private Integer userId;
    private String nickname;
    private String avatar;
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

    // Child reviews (appends or replies)
    private List<ReviewVO> children;
}
