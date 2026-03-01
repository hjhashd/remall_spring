package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.remall.entity.AfterSale;
import com.remall.entity.ContentModeration;
import com.remall.entity.Order;
import com.remall.mapper.AfterSaleMapper;
import com.remall.mapper.ContentModerationMapper;
import com.remall.mapper.OrderMapper;
import com.remall.mapper.UserMapper;
import com.remall.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final AfterSaleMapper afterSaleMapper;
    private final ContentModerationMapper contentModerationMapper;

    @Override
    public Map<String, Object> getDashboardStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 1. GMV
        // Assuming status 1(PAID), 2(SHIPPED), 3(COMPLETED) based on typical systems.
        // We'll fetch all non-cancelled/unpaid if possible.
        // Or we can just sum up real amounts from order table. Let's do a simple
        // count/sum for now.
        // If statuses are string or enums, we'll try basic query or get all and filter
        // to be safe against schema mismatches temporarily.
        List<Order> allOrders = orderMapper.selectList(new QueryWrapper<>());
        BigDecimal gmv = BigDecimal.ZERO;
        for (Order o : allOrders) {
            if (o.getStatus() != null && o.getStatus() >= 1 && o.getStatus() <= 3) {
                if (o.getTotalAmount() != null) {
                    gmv = gmv.add(o.getTotalAmount());
                }
            }
        }
        stats.put("gmv", gmv);

        // 2. New Users
        Long userCount = userMapper.selectCount(new QueryWrapper<>());
        stats.put("newUsers", userCount); // Since we mock 'new', we just output total user count.

        // 3. Pending After-sales
        // Assuming status 0=PENDING
        Long pendingAfterSales = afterSaleMapper.selectCount(new QueryWrapper<AfterSale>().eq("status", 0));
        stats.put("pendingAfterSales", pendingAfterSales);

        // 4. Content Moderation
        Long pendingModerations = contentModerationMapper
                .selectCount(new QueryWrapper<ContentModeration>().eq("status", 0)); // 0 = PENDING
        stats.put("pendingModerations", pendingModerations);

        return stats;
    }

    @Override
    public List<ContentModeration> getModerationList(Integer status) {
        QueryWrapper<ContentModeration> queryWrapper = new QueryWrapper<>();
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        queryWrapper.orderByDesc("created_at");
        return contentModerationMapper.selectList(queryWrapper);
    }

    @Override
    public boolean approveModeration(Long id) {
        ContentModeration moderation = contentModerationMapper.selectById(id);
        if (moderation != null && moderation.getStatus() == 0) { // 0 = PENDING, 1 = APPROVED, 2 = REJECTED
            moderation.setStatus(1);
            moderation.setProcessedAt(java.time.LocalDateTime.now());
            return contentModerationMapper.updateById(moderation) > 0;
        }
        return false;
    }

    @Override
    public boolean rejectModeration(Long id, String reason) {
        ContentModeration moderation = contentModerationMapper.selectById(id);
        if (moderation != null && moderation.getStatus() == 0) {
            moderation.setStatus(2);
            moderation.setReason(reason);
            moderation.setProcessedAt(java.time.LocalDateTime.now());
            return contentModerationMapper.updateById(moderation) > 0;
        }
        return false;
    }

    @Override
    public List<AfterSale> getAfterSaleList(Integer status) {
        QueryWrapper<AfterSale> queryWrapper = new QueryWrapper<>();
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        queryWrapper.orderByDesc("created_at");
        return afterSaleMapper.selectList(queryWrapper);
    }

    @Override
    public boolean resolveAfterSale(Long id, Integer status, String adminRemark) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale != null) {
            afterSale.setStatus(status);
            afterSale.setAdminRemark(adminRemark);
            afterSale.setProcessedAt(java.time.LocalDateTime.now());
            return afterSaleMapper.updateById(afterSale) > 0;
        }
        return false;
    }

    @Override
    public List<com.remall.entity.Order> getOrderList(Integer status) {
        QueryWrapper<com.remall.entity.Order> queryWrapper = new QueryWrapper<>();
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        queryWrapper.orderByDesc("created_at");
        return orderMapper.selectList(queryWrapper);
    }

    @Override
    public List<com.remall.entity.User> getUserList() {
        return userMapper.selectList(new QueryWrapper<com.remall.entity.User>().orderByDesc("created_at"));
    }

    @Override
    public boolean updateUserStatus(Long userId, Integer status) {
        com.remall.entity.User user = userMapper.selectById(userId);
        if (user != null) {
            user.setStatus(status);
            user.setUpdatedAt(java.time.LocalDateTime.now());
            return userMapper.updateById(user) > 0;
        }
        return false;
    }
}
