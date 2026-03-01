package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("after_sales")
public class AfterSale {

    @TableId(value = "after_sale_id", type = IdType.AUTO)
    private Long afterSaleId;

    private Long orderItemId;

    private String orderId;

    private Long userId;

    private Long sellerId;

    // 0-退货退款，1-换货，2-仅退款
    private Integer type;

    private String reason;

    // 0-申请中，1-卖家同意，2-卖家拒绝，3-处理中，4-已完成，5-待管理员处理，6-管理员同意，7-管理员拒绝
    private Integer status;

    private BigDecimal refundAmount;

    private String evidenceImages;

    private String trackingNumber;

    private String sellerRemark;

    private String adminRemark;

    private LocalDateTime createdAt;

    private LocalDateTime processedAt;

    private LocalDateTime completedAt;

    private LocalDateTime updatedAt;
}
