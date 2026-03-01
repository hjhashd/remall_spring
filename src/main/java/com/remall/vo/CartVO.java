package com.remall.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "Cart View Object")
public class CartVO {

    private Integer cartId;
    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal price;
    private Integer quantity;
    private Integer stock;
    private Boolean isSelected;

    // Calculated total price for this item
    private BigDecimal totalPrice;
}
