package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.entity.StatusLog;
import com.remall.mapper.StatusLogMapper;
import com.remall.service.StatusLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StatusLogServiceImpl extends ServiceImpl<StatusLogMapper, StatusLog> implements StatusLogService {

    @Override
    public void logStatusChange(String tableName, String recordId, String fieldName,
            String oldValue, String newValue,
            String oldValueName, String newValueName,
            Long operatorId, Integer operatorType, String remark) {
        StatusLog log = new StatusLog();
        log.setTableName(tableName);
        log.setRecordId(recordId);
        log.setFieldName(fieldName);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        log.setOldValueName(oldValueName);
        log.setNewValueName(newValueName);
        log.setOperatorId(operatorId);
        log.setOperatorType(operatorType);
        log.setRemark(remark);
        log.setCreatedAt(LocalDateTime.now());
        this.save(log);
    }

    @Override
    public List<StatusLog> getLogs(String tableName, String recordId) {
        return this.list(new LambdaQueryWrapper<StatusLog>()
                .eq(StatusLog::getTableName, tableName)
                .eq(StatusLog::getRecordId, recordId)
                .orderByDesc(StatusLog::getCreatedAt));
    }
}
