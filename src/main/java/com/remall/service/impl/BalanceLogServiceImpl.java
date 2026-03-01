package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.entity.BalanceLog;
import com.remall.mapper.BalanceLogMapper;
import com.remall.service.BalanceLogService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class BalanceLogServiceImpl extends ServiceImpl<BalanceLogMapper, BalanceLog> implements BalanceLogService {

    @Override
    public void addLog(Long userId, BigDecimal amount, Integer type, String orderId, Long afterSaleId, String remark,
            BigDecimal balanceAfter) {
        BalanceLog log = new BalanceLog();
        log.setUserId(userId);
        log.setAmount(amount);
        log.setType(type);
        log.setOrderId(orderId);
        log.setAfterSaleId(afterSaleId);
        log.setRemark(remark);
        log.setBalanceAfter(balanceAfter);
        log.setCreatedAt(LocalDateTime.now());
        this.save(log);
    }

    @Override
    public Page<BalanceLog> getLogs(Long userId, Integer page, Integer size) {
        LambdaQueryWrapper<BalanceLog> query = new LambdaQueryWrapper<>();
        query.eq(BalanceLog::getUserId, userId)
                .orderByDesc(BalanceLog::getCreatedAt);
        return this.page(new Page<>(page, size), query);
    }
}
