package com.remall.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
public class ReviewAppendDTO {
    @NotNull(message = "Parent Review ID cannot be null")
    private Integer reviewId;

    @NotBlank(message = "Content cannot be blank")
    private String content;

    private String images;
}
