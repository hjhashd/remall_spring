package com.remall.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.entity.BalanceLog;

import java.math.BigDecimal;

public interface BalanceLogService extends IService<BalanceLog> {
    /**
     * 添加余额变动记录
     * 
     * @param userId       用户ID
     * @param amount       变动金额
     * @param type         类型 (0-充值, 1-支付, 2-退款, 3-提现)
     * @param orderId      关联订单ID
     * @param afterSaleId  关联售后ID
     * @param remark       备注
     * @param balanceAfter 变动后余额
     */
    void addLog(Long userId, BigDecimal amount, Integer type, String orderId, Long afterSaleId, String remark,
            BigDecimal balanceAfter);

    /**
     * 分页查询用户余额变动历史
     */
    Page<BalanceLog> getLogs(Long userId, Integer page, Integer size);
}
