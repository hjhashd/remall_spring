package com.remall.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

@Data
public class ReviewCreateDTO {
    @NotBlank(message = "Order ID cannot be blank")
    private String orderId;

    @NotNull(message = "Order Item ID cannot be null")
    private Integer orderItemId;

    @NotNull(message = "Product ID cannot be null")
    private Integer productId;

    @NotNull(message = "Rating cannot be null")
    @Min(1)
    @Max(5)
    private Integer rating;

    @NotBlank(message = "Content cannot be blank")
    private String content;

    private String images;

    private Boolean isAnonymous;
}
