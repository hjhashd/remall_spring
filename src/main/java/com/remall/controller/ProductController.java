package com.remall.controller;

import com.remall.common.result.PageResult; // Ensure import
import com.remall.common.result.Result;
import com.remall.dto.ProductDTO;
import com.remall.entity.Category;
import com.remall.entity.Product;
import com.remall.service.CategoryService;
import com.remall.service.ProductService;
import com.remall.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Product Controller")
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @Operation(summary = "Get All Categories")
    @GetMapping("/categories")
    @com.remall.common.annotation.AnonymousAccess
    public Result<List<Category>> getCategories() {
        return Result.success(categoryService.listAll());
    }

    @Operation(summary = "Search Products")
    @GetMapping("/search")
    @com.remall.common.annotation.AnonymousAccess
    public Result<PageResult<ProductVO>> searchProducts(
            @Parameter(description = "Page Number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page Size") @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(productService.page(page, pageSize));
    }

    @Operation(summary = "Create Product")
    @PostMapping("/create")
    public Result<Product> create(@RequestBody @Validated ProductDTO productDTO) {
        // Interceptor ensures user is logged in before reaching here
        return Result.success(productService.create(productDTO));
    }

    @Operation(summary = "Get Product Detail")
    @GetMapping("/{id}")
    @com.remall.common.annotation.AnonymousAccess
    public Result<ProductVO> getDetail(@PathVariable Long id) {
        return Result.success(productService.getDetail(id));
    }

    @Operation(summary = "Toggle Favorite")
    @PostMapping("/{id}/favorite")
    public Result<Void> toggleFavorite(@PathVariable Long id) {
        productService.toggleFavorite(id);
        return Result.success();
    }

    @Operation(summary = "Get User Favorites")
    @GetMapping("/favorites")
    public Result<PageResult<Product>> getFavorites(
            @Parameter(description = "Page Number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page Size") @RequestParam(defaultValue = "10") int size) {
        return Result.success(productService.getFavorites(page, size));
    }
}
