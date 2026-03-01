package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.entity.StatusLog;

import java.util.List;

public interface StatusLogService extends IService<StatusLog> {
    /**
     * 记录状态变更
     */
    void logStatusChange(String tableName, String recordId, String fieldName,
            String oldValue, String newValue,
            String oldValueName, String newValueName,
            Long operatorId, Integer operatorType, String remark);

    /**
     * 获取记录的状态流转历史
     */
    List<StatusLog> getLogs(String tableName, String recordId);
}
