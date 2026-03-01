package com.remall.service;

import java.util.Map;
import java.util.List;
import com.remall.entity.ContentModeration;
import com.remall.entity.AfterSale;
import com.remall.entity.User;

public interface AdminService {
    Map<String, Object> getDashboardStatistics();

    // Moderation
    List<ContentModeration> getModerationList(Integer status);

    boolean approveModeration(Long id);

    boolean rejectModeration(Long id, String reason);

    // After-Sales
    List<AfterSale> getAfterSaleList(Integer status);

    boolean resolveAfterSale(Long id, Integer status, String adminRemark);

    // Orders
    List<com.remall.entity.Order> getOrderList(Integer status);

    // User Management
    List<User> getUserList();

    boolean updateUserStatus(Long userId, Integer status);
}
