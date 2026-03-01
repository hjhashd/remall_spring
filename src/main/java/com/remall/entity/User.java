package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("users")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    private String username;

    private String password;

    private String email;

    private String phone;

    private String avatar;

    private String nickname;

    private Integer gender;

    private java.time.LocalDate birthday;

    private String bio;

    private java.math.BigDecimal balance;

    private Integer points;

    private Integer userLevel;

    // Status: 0-Normal, 1-Disabled, 2-Pending
    private Integer status;

    private String role;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Use Integer for tinyint
    private Integer isDeleted;
}
