package com.remall.vo;

import com.remall.entity.Product;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Product View Object")
public class ProductVO extends Product {

    @Schema(description = "Is Favorited by Current User")
    private Boolean isFavorite;

    @Schema(description = "Seller Name")
    private String sellerName;

    @Schema(description = "Seller Avatar")
    private String sellerAvatar;

    @Schema(description = "Category Name")
    private String categoryName;
}
