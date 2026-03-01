package com.remall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("status_logs")
public class StatusLog {
    @TableId(type = IdType.AUTO)
    private Long logId;
    private String tableName;
    private String recordId;
    private String fieldName;
    private String oldValue;
    private String newValue;
    private String oldValueName;
    private String newValueName;
    private Long operatorId;
    /**
     * 0-系统，1-用户，2-管理员
     */
    private Integer operatorType;
    private String operatorIp;
    private String remark;
    private LocalDateTime createdAt;
}
