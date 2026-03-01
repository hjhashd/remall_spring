package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.dto.CartDTO;
import com.remall.service.CartService;
import com.remall.vo.CartVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Shopping Cart")
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "Add to Cart")
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Validated CartDTO cartDTO) {
        Long userId = UserContext.getUserId();
        cartService.add(userId, cartDTO);
        return Result.success();
    }

    @Operation(summary = "Get Cart List")
    @GetMapping("/list")
    public Result<List<CartVO>> list() {
        Long userId = UserContext.getUserId();
        return Result.success(cartService.list(userId));
    }

    @Operation(summary = "Update Cart Item")
    @PutMapping("/update")
    public Result<Void> update(@RequestBody CartDTO cartDTO) {
        Long userId = UserContext.getUserId();
        cartService.update(userId, cartDTO);
        return Result.success();
    }

    @Operation(summary = "Remove items from Cart")
    @DeleteMapping("/remove")
    public Result<Void> remove(@RequestBody List<Long> productIds) {
        Long userId = UserContext.getUserId();
        cartService.remove(userId, productIds);
        return Result.success();
    }

    @Operation(summary = "Get Cart Count")
    @GetMapping("/count")
    public Result<Integer> count() {
        Long userId = UserContext.getUserId();
        return Result.success(cartService.count(userId));
    }
}
