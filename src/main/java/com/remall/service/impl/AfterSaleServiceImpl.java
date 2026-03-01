package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.dto.AfterSaleApplyDTO;
import com.remall.dto.AfterSaleAuditDTO;
import com.remall.entity.AfterSale;
import com.remall.entity.Order;
import com.remall.entity.OrderItem;
import com.remall.entity.User;
import com.remall.mapper.AfterSaleMapper;
import com.remall.mapper.OrderItemMapper;
import com.remall.mapper.OrderMapper;
import com.remall.mapper.UserMapper;
import com.remall.service.AfterSaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.remall.entity.ChatMessage;
import com.remall.entity.UserChat;
import com.remall.service.ChatService;
import com.remall.websocket.ChatWebSocketHandler;

@Slf4j
@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl extends ServiceImpl<AfterSaleMapper, AfterSale> implements AfterSaleService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final UserMapper userMapper;
    private final com.remall.service.BalanceLogService balanceLogService;
    private final com.remall.service.StatusLogService statusLogService;
    private final ChatService chatService;
    private final ChatWebSocketHandler chatWebSocketHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyAfterSale(Long userId, AfterSaleApplyDTO dto) {
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此订单");
        }
        if (order.getStatus() < 1 || order.getStatus() >= 4) {
            throw new RuntimeException("当前订单状态不允许申请售后");
        }

        // 校验订单项是否存在且属于该订单
        OrderItem orderItem = orderItemMapper.selectById(dto.getOrderItemId());
        if (orderItem == null) {
            throw new RuntimeException("订单项不存在");
        }
        if (!orderItem.getOrderId().equals(dto.getOrderId())) {
            throw new RuntimeException("订单项不属于该订单");
        }

        // Check if already applied
        long count = this.count(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderItemId, dto.getOrderItemId())
                .in(AfterSale::getStatus, 0, 3, 5));
        if (count > 0) {
            throw new RuntimeException("该商品已存在处理中的售后记录");
        }

        AfterSale afterSale = new AfterSale();
        afterSale.setOrderItemId(dto.getOrderItemId());
        afterSale.setOrderId(dto.getOrderId());
        afterSale.setUserId(userId);
        afterSale.setSellerId(order.getSellerId());
        afterSale.setType(dto.getType());
        afterSale.setReason(dto.getReason());
        afterSale.setStatus(0); // 申请中
        afterSale.setRefundAmount(dto.getRefundAmount());
        afterSale.setEvidenceImages(dto.getEvidenceImages());
        afterSale.setCreatedAt(LocalDateTime.now());

        this.save(afterSale);

        // 记录状态变更
        statusLogService.logStatusChange("after_sales", afterSale.getAfterSaleId().toString(), "status",
                null, "0", null, "申请中", userId, 1, "买家发起售后申请: " + dto.getReason());

        // Update order status to 5 (AfterSales)
        order.setStatus(5);
        orderMapper.updateById(order);

        // Update order item status to 1 (售后中)
        orderItem.setItemStatus(1);
        orderItemMapper.updateById(orderItem);

        // Notify Seller via WebSocket
        try {
            Long sellerId = order.getSellerId();
            if (sellerId != null) {
                UserChat chat = chatService.getOrCreateChat(userId, sellerId);
                String notificationContent = "买家发起售后申请，请及时处理。订单号：" + order.getOrderId();
                ChatMessage msg = chatService.sendMessage(chat.getChatId(), userId, notificationContent, 3, null);
                chatWebSocketHandler.pushMessage(sellerId, msg);
            }
        } catch (Exception e) {
            log.error("Failed to send after-sale apply notification", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditAfterSale(Long sellerId, AfterSaleAuditDTO dto) {
        AfterSale afterSale = this.getById(dto.getAfterSaleId());
        if (afterSale == null) {
            throw new RuntimeException("售后记录不存在");
        }
        if (!afterSale.getSellerId().equals(sellerId)) {
            throw new RuntimeException("无权审核此售后单");
        }
        if (afterSale.getStatus() != 0) {
            throw new RuntimeException("售后单当前状态不允许审核");
        }

        afterSale.setProcessedAt(LocalDateTime.now());
        afterSale.setSellerRemark(dto.getSellerRemark());

        if (!dto.getIsApproved()) {
            afterSale.setStatus(2); // 拒绝
            // 更新订单项状态为 3 (售后拒绝)
            OrderItem orderItem = orderItemMapper.selectById(afterSale.getOrderItemId());
            if (orderItem != null) {
                orderItem.setItemStatus(3);
                orderItemMapper.updateById(orderItem);
            }
        } else {
            // 为满足毕业设计演示需求：卖家同意即视为售后成功，直接完成并退款（跳过退货环节）
            afterSale.setStatus(4); // 已完成
            afterSale.setCompletedAt(LocalDateTime.now());
            refundToUser(afterSale.getOrderId(), afterSale.getRefundAmount(), afterSale.getOrderItemId(),
                    afterSale.getAfterSaleId());
            log.info("毕设演示模式：卖家同意后直接触发退款。单号: {}", afterSale.getAfterSaleId());
        }

        this.updateById(afterSale);

        // 记录状态变更
        String newStatusName = afterSale.getStatus() == 2 ? "卖家拒绝"
                : (afterSale.getStatus() == 4 ? "退款完成" : "卖家同意，待买家退货");
        statusLogService.logStatusChange("after_sales", afterSale.getAfterSaleId().toString(), "status",
                "0", afterSale.getStatus().toString(), "申请中", newStatusName, sellerId, 2, dto.getSellerRemark());

        // Notify Buyer via WebSocket
        try {
            Long buyerId = afterSale.getUserId();
            if (buyerId != null) {
                UserChat chat = chatService.getOrCreateChat(sellerId, buyerId);
                String notificationContent = "您的售后申请有了新的进度（" + newStatusName + "）。订单号：" + afterSale.getOrderId();
                ChatMessage msg = chatService.sendMessage(chat.getChatId(), sellerId, notificationContent, 3, null);
                chatWebSocketHandler.pushMessage(buyerId, msg);
            }
        } catch (Exception e) {
            log.error("Failed to send after-sale audit notification", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void fillReturnLogistics(Long userId, Long afterSaleId, String trackingNumber) {
        AfterSale afterSale = this.getById(afterSaleId);
        if (afterSale == null)
            throw new RuntimeException("售后记录不存在");
        if (!afterSale.getUserId().equals(userId))
            throw new RuntimeException("无权操作");
        if (afterSale.getStatus() != 1)
            throw new RuntimeException("当前状态不可填写单号");

        afterSale.setTrackingNumber(trackingNumber);
        afterSale.setStatus(3); // 处理中（货物在路上）
        this.updateById(afterSale);

        statusLogService.logStatusChange("after_sales", afterSaleId.toString(), "status",
                "1", "3", "卖家同意", "买家已寄回", userId, 1, "买家填写物流单号: " + trackingNumber);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long sellerId, Long afterSaleId) {
        AfterSale afterSale = this.getById(afterSaleId);
        if (afterSale == null)
            throw new RuntimeException("售后记录不存在");
        if (!afterSale.getSellerId().equals(sellerId))
            throw new RuntimeException("无权操作");
        if (afterSale.getStatus() != 3)
            throw new RuntimeException("当前状态不可确认收货");

        afterSale.setStatus(4); // 已完成
        afterSale.setCompletedAt(LocalDateTime.now());
        this.updateById(afterSale);

        // 记录状态变更
        statusLogService.logStatusChange("after_sales", afterSaleId.toString(), "status",
                "3", "4", "买家已寄回", "退款成功", sellerId, 2, "卖家确认收货并触发退款");

        // 触发退款
        refundToUser(afterSale.getOrderId(), afterSale.getRefundAmount(), afterSale.getOrderItemId(),
                afterSale.getAfterSaleId());
    }

    private void refundToUser(String orderId, BigDecimal refundAmount, Long orderItemId, Long afterSaleId) {
        Order order = orderMapper.selectById(orderId);
        if (order != null) {
            order.setStatus(6); // 标记订单为已退款
            orderMapper.updateById(order);

            // 更新订单项状态为 2 (已退款)
            OrderItem orderItem = orderItemMapper.selectById(orderItemId);
            if (orderItem != null) {
                orderItem.setItemStatus(2);
                orderItemMapper.updateById(orderItem);
            }

            // 强制将退款返回至用户余额 (简化流程，不区分第三方支付)
            User user = userMapper.selectById(order.getUserId());
            if (user != null) {
                BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
                BigDecimal newBalance = currentBalance.add(refundAmount);
                user.setBalance(newBalance);
                userMapper.updateById(user);

                // 记录余额变动日志
                balanceLogService.addLog(user.getUserId(), refundAmount, 2, orderId, afterSaleId,
                        "售后退款成功: " + orderId, newBalance);

                log.info("退款成功，已原路退回至用户余额。用户ID: {}, 订单ID: {}, 金额: {}",
                        user.getUserId(), orderId, refundAmount);

                // Notify Buyer via WebSocket
                try {
                    Long sellerId = order.getSellerId();
                    Long buyerId = user.getUserId();
                    if (sellerId != null && buyerId != null) {
                        UserChat chat = chatService.getOrCreateChat(sellerId, buyerId);
                        String notificationContent = "退款已成功打入您的钱包余额，金额：¥" + refundAmount + "。订单号：" + orderId;
                        ChatMessage msg = chatService.sendMessage(chat.getChatId(), sellerId, notificationContent, 3,
                                null);
                        chatWebSocketHandler.pushMessage(buyerId, msg);
                    }
                } catch (Exception e) {
                    log.error("Failed to send refund success notification", e);
                }
            } else {
                log.warn("退款失败：未找到订单所属用户。订单ID: {}", orderId);
            }
        }
    }

    @Override
    public Page<AfterSale> getMyAfterSales(Long userId, Integer status, Integer page, Integer size) {
        LambdaQueryWrapper<AfterSale> query = new LambdaQueryWrapper<>();
        query.eq(AfterSale::getUserId, userId);
        if (status != null && status != -1) {
            query.eq(AfterSale::getStatus, status);
        }
        query.orderByDesc(AfterSale::getCreatedAt);
        return this.page(new Page<>(page, size), query);
    }

    @Override
    public Page<AfterSale> getSellerAfterSales(Long sellerId, Integer status, Integer page, Integer size) {
        LambdaQueryWrapper<AfterSale> query = new LambdaQueryWrapper<>();
        query.eq(AfterSale::getSellerId, sellerId);
        if (status != null && status != -1) {
            query.eq(AfterSale::getStatus, status);
        }
        query.orderByDesc(AfterSale::getCreatedAt);
        return this.page(new Page<>(page, size), query);
    }

    @Override
    public AfterSale getByOrderItemId(Long orderItemId) {
        return this.getOne(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderItemId, orderItemId)
                .orderByDesc(AfterSale::getCreatedAt)
                .last("LIMIT 1"));
    }
}
