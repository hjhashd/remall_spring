package com.remall.controller;

import com.remall.common.result.PageResult;
import com.remall.common.result.Result;
import com.remall.entity.Category;
import com.remall.vo.ProductVO;
import com.remall.service.CategoryService;
import com.remall.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Home Controller")
@RestController
@RequestMapping("/home")
@com.remall.common.annotation.AnonymousAccess
@RequiredArgsConstructor
public class HomeController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @Operation(summary = "Get Home Page Data")
    @GetMapping("/content")
    public Result<Map<String, Object>> getHomeContent() {
        Map<String, Object> data = new HashMap<>();

        // 1. Categories
        List<Category> categories = categoryService.listAll();
        data.put("categories", categories);

        // 2. Featured/Latest Products (Page 1, size 8)
        PageResult<ProductVO> products = productService.page(1, 8);
        data.put("products", products.getList());

        // 3. Hero Slides (Mock for now, or fetch from DB if table exists)
        // Since no carousel table in SQL provided, we return a mock list or handle in
        // frontend default
        // Let's add a placeholder
        data.put("slides", List.of(
                Map.of("id", 1, "image", "https://images.unsplash.com/photo-1556742049-0cfed4f7a07d", "title",
                        "Welcome to ReMall"),
                Map.of("id", 2, "image", "https://images.unsplash.com/photo-1556742049-0cfed4f7a07d", "title",
                        "Best Second Hand Deals")));

        return Result.success(data);
    }

    @Operation(summary = "Get Product List")
    @GetMapping("/products")
    public Result<PageResult<ProductVO>> getProducts(
            @Parameter(description = "Page Number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page Size") @RequestParam(defaultValue = "10") int size) {
        return Result.success(productService.page(page, size));
    }
}
