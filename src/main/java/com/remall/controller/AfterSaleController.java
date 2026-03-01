package com.remall.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.remall.common.result.Result;
import com.remall.common.context.UserContext;
import com.remall.dto.AfterSaleApplyDTO;
import com.remall.dto.AfterSaleAuditDTO;
import com.remall.entity.AfterSale;
import com.remall.service.AfterSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/after-sale")
@RequiredArgsConstructor
@Tag(name = "售后服务接口")
public class AfterSaleController {

    private final AfterSaleService afterSaleService;
    private final com.remall.service.StatusLogService statusLogService;

    @PostMapping("/apply")
    @Operation(summary = "买家申请售后")
    public Result<Void> applyAfterSale(@Valid @RequestBody AfterSaleApplyDTO dto) {
        afterSaleService.applyAfterSale(UserContext.getUserId(), dto);
        return Result.success();
    }

    @PostMapping("/audit")
    @Operation(summary = "卖家审核售后")
    public Result<Void> auditAfterSale(@Valid @RequestBody AfterSaleAuditDTO dto) {
        afterSaleService.auditAfterSale(UserContext.getUserId(), dto);
        return Result.success();
    }

    @PostMapping("/{id}/return-shipping")
    @Operation(summary = "买家回填退货单号")
    public Result<Void> fillReturnLogistics(@PathVariable Long id, @RequestParam String trackingNumber) {
        afterSaleService.fillReturnLogistics(UserContext.getUserId(), id, trackingNumber);
        return Result.success();
    }

    @PostMapping("/{id}/confirm-receipt")
    @Operation(summary = "Seller confirm receipt")
    public Result<Void> confirmReceipt(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        afterSaleService.confirmReceipt(sellerId, id);
        return Result.success();
    }

    @GetMapping("/{id}/logs")
    @Operation(summary = "Get after-sale status logs")
    public Result<List<com.remall.entity.StatusLog>> getStatusLogs(@PathVariable Long id) {
        return Result.success(statusLogService.getLogs("after_sales", id.toString()));
    }

    @GetMapping("/list")
    @Operation(summary = "买家查看售后列表")
    public Result<Page<AfterSale>> getMyAfterSales(
            @RequestParam(required = false, defaultValue = "-1") Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(afterSaleService.getMyAfterSales(UserContext.getUserId(), status, page, size));
    }

    @GetMapping("/seller/list")
    @Operation(summary = "卖家查看售后记录")
    public Result<Page<AfterSale>> getSellerAfterSales(
            @RequestParam(required = false, defaultValue = "-1") Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(afterSaleService.getSellerAfterSales(UserContext.getUserId(), status, page, size));
    }

    @GetMapping("/item/{itemId}")
    @Operation(summary = "获取某订单项的最新售后记录")
    public Result<AfterSale> getByOrderItemId(@PathVariable Long itemId) {
        return Result.success(afterSaleService.getByOrderItemId(itemId));
    }
}
