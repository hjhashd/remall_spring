package com.remall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Order Creation DTO")
public class OrderCreateDTO {

    @Schema(description = "Payment Method: wechat, alipay, balance")
    @NotNull(message = "Payment method is required")
    private String paymentMethod;

    @Schema(description = "User Remark")
    private String userRemark;

    // In a real app, addressId would be required.
    // For this MVP, we might simulate or require it if Address module exists.
    // Based on SQL, we have user_addresses table.
    @Schema(description = "Shipping Address ID")
    private Integer addressId;

    // Fallback: minimal address info if no ID provided (optional)
    private String receiverName;
    private String receiverPhone;
    private String shippingAddress;
}
