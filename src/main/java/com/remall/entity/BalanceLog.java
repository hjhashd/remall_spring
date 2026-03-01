package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("balance_logs")
public class BalanceLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private BigDecimal amount;
    // 变动类型：0-充值，1-支付，2-退款，3-提现
    private Integer type;
    private String orderId;
    private Long afterSaleId;
    private String remark;
    private BigDecimal balanceAfter;
    private LocalDateTime createdAt;
}
