package com.remall.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class ProductStatusDTO {
    @NotNull(message = "Status cannot be empty")
    private Integer status;
}
