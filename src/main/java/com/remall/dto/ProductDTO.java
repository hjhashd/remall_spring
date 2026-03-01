package com.remall.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class ProductDTO {
    @NotBlank(message = "Product name cannot be empty")
    private String name;

    private String description;

    @NotNull(message = "Price cannot be empty")
    private BigDecimal price;

    private BigDecimal originalPrice;

    @NotNull(message = "Stock cannot be empty")
    private Integer stock;

    @NotNull(message = "Category cannot be empty")
    private Long categoryId;

    private String mainImage;

    private String images;

    private Integer conditionLevel;

    private String brand;
}
