package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "ai_review_summary", autoResultMap = true)
public class AIReviewSummary {

    @TableId(value = "summary_id", type = IdType.AUTO)
    private Long summaryId;

    private Long productId;

    private Double overallRating;

    private String summary;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> pros;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> cons;

    private String purchaseAdvice;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;

    private Integer totalReviews;

    private LocalDateTime generatedAt;

    private LocalDateTime updatedAt;
}
