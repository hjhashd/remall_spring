package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("cart")
@Schema(description = "Shopping Cart Item")
public class Cart {

    @TableId(value = "cart_id", type = IdType.AUTO)
    private Integer cartId;

    private Long userId;

    private Long productId;

    private Integer quantity;

    private Boolean isSelected;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
