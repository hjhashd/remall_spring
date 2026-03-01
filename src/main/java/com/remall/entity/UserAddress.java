package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户收货地址实体类
 */
@Data
@TableName("user_addresses")
public class UserAddress implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "address_id", type = IdType.AUTO)
    private Integer addressId;

    private Long userId;

    private String receiverName;

    private String receiverPhone;

    private String province;

    private String city;

    private String district;

    private String detailAddress;

    /**
     * 是否默认：0-否，1-是
     */
    private Integer isDefault;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /**
     * 是否删除：0-否，1-是
     */
    private Integer isDeleted;
}
