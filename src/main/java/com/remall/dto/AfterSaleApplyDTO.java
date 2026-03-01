package com.remall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AfterSaleApplyDTO {

    @NotBlank(message = "订单ID不能为空")
    private String orderId;

    @NotNull(message = "订单项ID不能为空")
    private Long orderItemId;

    @NotNull(message = "售后类型不能为空")
    private Integer type;

    @NotBlank(message = "申请原因不能为空")
    private String reason;

    @NotNull(message = "退款金额不能为空")
    private BigDecimal refundAmount;

    private String evidenceImages;
}
