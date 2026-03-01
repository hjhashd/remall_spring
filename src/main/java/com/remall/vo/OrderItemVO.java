package com.remall.vo;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class OrderItemVO {
    private Integer itemId;
    private Long productId;
    private String productName;
    private String productImage;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private Integer itemStatus;
    private Boolean isReviewed;
    private Long afterSaleId;
    private Integer afterSaleStatus;
}
