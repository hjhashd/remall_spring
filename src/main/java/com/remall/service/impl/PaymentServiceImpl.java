package com.remall.service.impl;

import com.remall.entity.Order;
import com.remall.entity.User;
import com.remall.mapper.OrderMapper;
import com.remall.mapper.UserMapper;
import com.remall.service.PaymentService;
import com.remall.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final OrderService orderService;
    private final com.remall.service.BalanceLogService balanceLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payByBalance(Long userId, String orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (order.getStatus() != 0) {
            throw new RuntimeException("Order status is not Pending Payment");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }

        BigDecimal totalAmount = order.getTotalAmount();
        if (user.getBalance().compareTo(totalAmount) < 0) {
            throw new RuntimeException("账户余额不足，请前往个人钱包充值");
        }

        // Deduct balance
        BigDecimal newBalance = user.getBalance().subtract(totalAmount);
        user.setBalance(newBalance);
        userMapper.updateById(user);

        // Record balance log (type 1 = 支付)
        balanceLogService.addLog(userId, totalAmount.negate(), 1, orderId, null,
                "订单支付扣款: " + orderId, newBalance);

        // Use order service to complete payment (send notifications, update state)
        // Set payment method to balance explicitly if it wasn't
        order.setPaymentMethod("balance");
        orderMapper.updateById(order);

        orderService.payOrder(userId, orderId);
    }
}
