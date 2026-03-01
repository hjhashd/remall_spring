package com.remall.controller;

import com.remall.common.annotation.AdminOnly;
import com.remall.common.result.Result;
import com.remall.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @AdminOnly
    @GetMapping("/statistics/dashboard")
    public Result<Map<String, Object>> getDashboardStatistics() {
        return Result.success(adminService.getDashboardStatistics());
    }

    // --- Content Moderation ---
    @AdminOnly
    @GetMapping("/moderation")
    public Result<java.util.List<com.remall.entity.ContentModeration>> getModerationList(
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer status) {
        return Result.success(adminService.getModerationList(status));
    }

    @AdminOnly
    @org.springframework.web.bind.annotation.PostMapping("/moderation/{id}/approve")
    public Result<Void> approveModeration(@org.springframework.web.bind.annotation.PathVariable Long id) {
        boolean success = adminService.approveModeration(id);
        return success ? Result.success() : Result.failed("Approve failed");
    }

    @AdminOnly
    @org.springframework.web.bind.annotation.PostMapping("/moderation/{id}/reject")
    public Result<Void> rejectModeration(@org.springframework.web.bind.annotation.PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam String reason) {
        boolean success = adminService.rejectModeration(id, reason);
        return success ? Result.success() : Result.failed("Reject failed");
    }

    // --- After-Sales Arbitration ---
    @AdminOnly
    @GetMapping("/after-sales")
    public Result<java.util.List<com.remall.entity.AfterSale>> getAfterSaleList(
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer status) {
        return Result.success(adminService.getAfterSaleList(status));
    }

    @AdminOnly
    @org.springframework.web.bind.annotation.PostMapping("/after-sales/{id}/resolve")
    public Result<Void> resolveAfterSale(
            @org.springframework.web.bind.annotation.PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam Integer status,
            @org.springframework.web.bind.annotation.RequestParam String adminRemark) {
        boolean success = adminService.resolveAfterSale(id, status, adminRemark);
        return success ? Result.success() : Result.failed("Resolve failed");
    }

    // --- User Pool Management ---
    @AdminOnly
    @GetMapping("/orders")
    public Result<java.util.List<com.remall.entity.Order>> getOrderList(
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer status) {
        return Result.success(adminService.getOrderList(status));
    }

    @AdminOnly
    @GetMapping("/users")
    public Result<java.util.List<com.remall.entity.User>> getUserList() {
        return Result.success(adminService.getUserList());
    }

    @AdminOnly
    @org.springframework.web.bind.annotation.PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(
            @org.springframework.web.bind.annotation.PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam Integer status) {
        boolean success = adminService.updateUserStatus(id, status);
        return success ? Result.success() : Result.failed("Update status failed");
    }
}
