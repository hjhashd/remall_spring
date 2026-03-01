package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.entity.UserAddress;
import com.remall.service.UserAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Address Controller")
@RestController
@RequestMapping("/address")
@RequiredArgsConstructor
public class AddressController {

    private final UserAddressService addressService;

    @Operation(summary = "获取当前用户的收货地址列表")
    @GetMapping("/list")
    public Result<List<UserAddress>> list() {
        Long userId = UserContext.getUserId();
        return Result.success(addressService.listByUserId(userId));
    }

    @Operation(summary = "创建收货地址")
    @PostMapping("/create")
    public Result<UserAddress> create(@RequestBody UserAddress address) {
        Long userId = UserContext.getUserId();
        return Result.success(addressService.createAddress(userId, address));
    }

    @Operation(summary = "更新收货地址")
    @PutMapping("/update")
    public Result<UserAddress> update(@RequestBody UserAddress address) {
        Long userId = UserContext.getUserId();
        return Result.success(addressService.updateAddress(userId, address));
    }

    @Operation(summary = "删除收货地址")
    @DeleteMapping("/remove/{id}")
    public Result<Boolean> remove(@PathVariable Integer id) {
        Long userId = UserContext.getUserId();
        return Result.success(addressService.deleteAddress(userId, id));
    }

    @Operation(summary = "设为默认地址")
    @PatchMapping("/default/{id}")
    public Result<Boolean> setDefault(@PathVariable Integer id) {
        Long userId = UserContext.getUserId();
        return Result.success(addressService.setDefaultAddress(userId, id));
    }
}
