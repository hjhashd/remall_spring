package com.remall.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.remall.common.annotation.SellerOnly;
import com.remall.common.context.UserContext;
import com.remall.common.result.PageResult;
import com.remall.common.result.Result;
import com.remall.dto.ProductDTO;
import com.remall.dto.ProductStatusDTO;
import com.remall.entity.Order;
import com.remall.entity.Product;
import com.remall.service.FileUploadService;
import com.remall.service.OrderService;
import com.remall.service.ProductService;
import com.remall.vo.ProductVO;
import com.remall.vo.SellerDashboardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Seller Product Controller")
@RestController
@RequestMapping("/seller")
@SellerOnly
@RequiredArgsConstructor
public class SellerProductController {

    private final ProductService productService;
    private final FileUploadService fileUploadService;
    private final OrderService orderService;

    @Operation(summary = "Publish Product")
    @PostMapping("/products")
    public Result<Product> publishProduct(@RequestBody @Validated ProductDTO productDTO) {
        // productService.create() already gets the user context and sets sellerId and
        // status to 1
        Product product = productService.create(productDTO);
        return Result.success(product);
    }

    @Operation(summary = "Edit Product")
    @PutMapping("/products/{id}")
    public Result<Product> editProduct(@PathVariable Long id, @RequestBody @Validated ProductDTO productDTO) {
        Long sellerId = UserContext.getUserId();
        Product product = productService.getById(id);

        if (product == null || product.getIsDeleted() == 1 || !product.getSellerId().equals(sellerId)) {
            return Result.failed("Product not found or not owned by you");
        }

        BeanUtil.copyProperties(productDTO, product, "productId", "sellerId", "viewCount", "likeCount", "status",
                "rejectReason", "createdAt", "updatedAt", "isDeleted");
        product.setStatus(0); // Set to pending review after edit

        productService.updateById(product);
        return Result.success(product);
    }

    @Operation(summary = "Change Product Status")
    @PatchMapping("/products/{id}/status")
    public Result<Boolean> changeStatus(@PathVariable Long id, @RequestBody @Validated ProductStatusDTO statusDTO) {
        Long sellerId = UserContext.getUserId();
        Product product = productService.getById(id);

        if (product == null || product.getIsDeleted() == 1 || !product.getSellerId().equals(sellerId)) {
            return Result.failed("Product not found or not owned by you");
        }

        product.setStatus(statusDTO.getStatus());
        productService.updateById(product);
        return Result.success(true);
    }

    @Operation(summary = "Delete Product")
    @DeleteMapping("/products/{id}")
    public Result<Boolean> deleteProduct(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        Product product = productService.getById(id);

        if (product == null || product.getIsDeleted() == 1 || !product.getSellerId().equals(sellerId)) {
            return Result.failed("Product not found or not owned by you");
        }

        product.setIsDeleted(1);
        productService.updateById(product);
        return Result.success(true);
    }

    @Operation(summary = "List Seller Products")
    @GetMapping("/products")
    public Result<PageResult<ProductVO>> listSellerProducts(
            @RequestParam(required = false, defaultValue = "-1") Integer status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Long sellerId = UserContext.getUserId();
        Page<Product> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<Product> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Product::getSellerId, sellerId)
                .eq(Product::getIsDeleted, 0);

        if (status != -1) {
            queryWrapper.eq(Product::getStatus, status);
        }

        queryWrapper.orderByDesc(Product::getCreatedAt);

        productService.page(page, queryWrapper);

        List<ProductVO> voList = page.getRecords().stream().map(product -> {
            ProductVO vo = new ProductVO();
            BeanUtil.copyProperties(product, vo);
            return vo;
        }).collect(Collectors.toList());

        return Result
                .success(PageResult.restPage(voList, (int) page.getCurrent(), (int) page.getSize(), page.getTotal()));
    }

    @Operation(summary = "Upload Product Image")
    @PostMapping("/upload/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        String url = fileUploadService.uploadProductImage(file);
        return Result.success(url);
    }

    @Operation(summary = "Get Seller Dashboard Data")
    @GetMapping("/dashboard")
    public Result<SellerDashboardVO> getDashboard() {
        Long sellerId = UserContext.getUserId();
        SellerDashboardVO dashboard = new SellerDashboardVO();

        // Product stats
        dashboard.setTotalProducts((int) productService.count(
                new LambdaQueryWrapper<Product>().eq(Product::getSellerId, sellerId).eq(Product::getIsDeleted, 0)));
        dashboard.setOnSaleProducts((int) productService.count(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, sellerId).eq(Product::getIsDeleted, 0).eq(Product::getStatus, 1)));
        dashboard.setPendingProducts((int) productService.count(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, sellerId).eq(Product::getIsDeleted, 0).eq(Product::getStatus, 0)));

        // Order stats
        List<Order> sellerOrders = orderService.list(new LambdaQueryWrapper<Order>().eq(Order::getSellerId, sellerId));
        dashboard.setTotalOrders(sellerOrders.size());

        long pendingShip = sellerOrders.stream().filter(o -> o.getStatus() == 1).count();
        dashboard.setPendingShipOrders((int) pendingShip);

        // Revenue
        BigDecimal totalRevenue = sellerOrders.stream()
                .filter(o -> o.getStatus() >= 1 && o.getStatus() <= 4) // Paid or later
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dashboard.setTotalRevenue(totalRevenue);

        // Monthly revenue - simple approach for now
        java.time.LocalDateTime startOfMonth = java.time.LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0)
                .withSecond(0);
        BigDecimal monthRevenue = sellerOrders.stream()
                .filter(o -> o.getStatus() >= 1 && o.getStatus() <= 4)
                .filter(o -> o.getCreatedAt().isAfter(startOfMonth))
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dashboard.setMonthRevenue(monthRevenue);

        return Result.success(dashboard);
    }
}
