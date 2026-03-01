package com.remall.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AfterSaleAuditDTO {

    @NotNull(message = "售后单ID不能为空")
    private Long afterSaleId;

    @NotNull(message = "审核结果不能为空")
    private Boolean isApproved;

    private String sellerRemark;
}
