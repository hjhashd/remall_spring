package com.remall.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "Order View Object")
public class OrderVO {
    private String orderId;
    private Long sellerId;
    private Long userId;
    private String sellerName; // Optional, if needed
    private BigDecimal totalAmount;
    private Integer status;
    private String statusText;
    private String paymentMethod;
    private String receiverName;
    private String shippingAddress;
    private LocalDateTime createdAt;

    private List<OrderItemVO> items;
}
