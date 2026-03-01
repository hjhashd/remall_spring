package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("products")
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "product_id", type = IdType.AUTO)
    private Long productId;

    private Long sellerId;

    private Long categoryId;

    private String name;

    private String description;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private Integer stock;

    private String mainImage;

    // JSON string in DB
    private String images;

    // 0-New, 1-Almost New, etc.
    private Integer conditionLevel;

    private String brand;

    private Integer viewCount;

    private Integer likeCount;

    // 0-Pending, 1-Active, 2-Sold, 3-Off shelf, 4-Rejected
    private Integer status;

    private String rejectReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer isDeleted;
}
