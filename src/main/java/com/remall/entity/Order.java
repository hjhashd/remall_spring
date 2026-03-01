package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
@Schema(description = "Order")
public class Order {

    @TableId(value = "order_id", type = IdType.INPUT)
    private String orderId;

    private Long userId;

    private Long sellerId;

    private BigDecimal totalAmount;

    @Schema(description = "Order Status: 0-Unpaid, 1-Paid/Unshipped, 2-Shipped, 3-Completed, 4-Cancelled, 5-AfterSales, 6-Refunded")
    private Integer status;

    private Integer shippingAddressId;

    private String paymentMethod;

    private String transactionId;

    private String receiverName;

    private String receiverPhone;

    private String shippingAddress;

    private String shippingCompany;

    private String trackingNumber;

    private String logisticsStatus;

    private String userRemark;

    private LocalDateTime paidAt;

    private LocalDateTime shippedAt;

    private LocalDateTime receivedAt;

    private LocalDateTime completedAt;

    private LocalDateTime cancelledAt;

    private String cancelReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Boolean isDeleted;
}
