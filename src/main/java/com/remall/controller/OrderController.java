package com.remall.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.dto.OrderCreateDTO;
import com.remall.service.OrderService;
import com.remall.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Order Controller")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "Create Order (Checkout)")
    @PostMapping("/create")
    public Result<String> createOrder(@RequestBody @Validated OrderCreateDTO orderCreateDTO) {
        Long userId = UserContext.getUserId();
        return Result.success(orderService.createOrder(userId, orderCreateDTO));
    }

    @Operation(summary = "Pay Order (Mock)")
    @PostMapping("/{orderId}/pay")
    public Result<Void> payOrder(@PathVariable String orderId) {
        Long userId = UserContext.getUserId();
        orderService.payOrder(userId, orderId);
        return Result.success();
    }

    @Operation(summary = "Ship Order (Mock)")
    @PostMapping("/{orderId}/ship")
    public Result<Void> shipOrder(@PathVariable String orderId) {
        orderService.shipOrder(orderId);
        return Result.success();
    }

    @Operation(summary = "Receive Order")
    @PostMapping("/{orderId}/receive")
    public Result<Void> receiveOrder(@PathVariable String orderId) {
        Long userId = UserContext.getUserId();
        orderService.receiveOrder(userId, orderId);
        return Result.success();
    }

    @Operation(summary = "Cancel Order")
    @PostMapping("/{orderId}/cancel")
    public Result<Void> cancelOrder(@PathVariable String orderId) {
        Long userId = UserContext.getUserId();
        orderService.cancelOrder(userId, orderId);
        return Result.success();
    }

    @Operation(summary = "Remind Shipment")
    @PostMapping("/{orderId}/remind")
    public Result<Void> remindShipment(@PathVariable String orderId) {
        Long userId = UserContext.getUserId();
        orderService.remindShipment(userId, orderId);
        return Result.success();
    }

    @Operation(summary = "Get Order Detail")
    @GetMapping("/{orderId}")
    public Result<OrderVO> getOrderDetail(@PathVariable String orderId) {
        Long userId = UserContext.getUserId();
        return Result.success(orderService.getOrderDetail(userId, orderId));
    }

    @Operation(summary = "List My Orders")
    @GetMapping("/list")
    public Result<Page<OrderVO>> listMyOrders(
            @RequestParam(required = false, defaultValue = "-1") Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = UserContext.getUserId();
        return Result.success(orderService.listMyOrders(userId, status, page, size));
    }

    @Operation(summary = "List Seller Orders")
    @GetMapping("/seller/list")
    public Result<Page<OrderVO>> listSellerOrders(
            @RequestParam(required = false, defaultValue = "-1") Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long sellerId = UserContext.getUserId();
        return Result.success(orderService.listSellerOrders(sellerId, status, page, size));
    }
}
