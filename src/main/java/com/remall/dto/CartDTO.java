package com.remall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Shopping Cart DTO")
public class CartDTO {

    @Schema(description = "Product ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Product ID cannot be null")
    private Long productId;

    @Schema(description = "Product Quantity", requiredMode = Schema.RequiredMode.REQUIRED)
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @Schema(description = "Is Selected")
    private Boolean isSelected;
}
