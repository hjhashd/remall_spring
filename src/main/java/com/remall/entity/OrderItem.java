package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("order_items")
@Schema(description = "Order Item")
public class OrderItem {

    @TableId(value = "item_id", type = IdType.AUTO)
    private Integer itemId;

    private String orderId;

    private Long productId;

    private String productName;

    private String productImage;

    private Integer quantity;

    private BigDecimal unitPrice;

    private BigDecimal totalPrice;

    private Integer conditionLevel;

    private Integer itemStatus;

    private Boolean isReviewed;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
