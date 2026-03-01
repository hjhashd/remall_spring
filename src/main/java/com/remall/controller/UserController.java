package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.dto.LoginDTO;
import com.remall.dto.RegisterDTO;
import com.remall.entity.User;
import com.remall.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "User Controller")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "User Login")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody @Validated LoginDTO loginDTO) {
        return Result.success(userService.login(loginDTO));
    }

    @Operation(summary = "User Register")
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody @Validated RegisterDTO registerDTO) {
        return Result.success(userService.register(registerDTO));
    }

    @Operation(summary = "Get Current User Info")
    @GetMapping("/info")
    public Result<User> getUserInfo() {
        Long userId = UserContext.getUserId();
        User user = userService.getById(userId);
        if (user != null) {
            user.setPassword(null); // Simple safety measure: don't return password
        }
        return Result.success(user);
    }

    @Operation(summary = "Update User Profile")
    @PutMapping("/profile")
    public Result<User> updateProfile(@RequestBody com.remall.dto.UserProfileDTO profileDTO) {
        Long userId = UserContext.getUserId();
        User user = userService.updateProfile(userId, profileDTO);
        user.setPassword(null);
        return Result.success(user);
    }

    @Operation(summary = "Upload Avatar")
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        Long userId = UserContext.getUserId();
        String avatarUrl = userService.uploadAvatar(userId, file);
        return Result.success(avatarUrl);
    }

    @Operation(summary = "Get User Balance")
    @GetMapping("/balance")
    public Result<java.math.BigDecimal> getBalance() {
        Long userId = UserContext.getUserId();
        return Result.success(userService.getBalance(userId));
    }

    @Operation(summary = "Recharge Balance Simulator")
    @PostMapping("/recharge")
    public Result<java.math.BigDecimal> recharge(@RequestBody @Validated com.remall.dto.RechargeDTO rechargeDTO) {
        Long userId = UserContext.getUserId();
        return Result.success(userService.recharge(userId, rechargeDTO.getAmount()));
    }

    @Operation(summary = "Become a Seller")
    @PostMapping("/become-seller")
    public Result<Map<String, Object>> becomeSeller() {
        Long userId = UserContext.getUserId();
        String newToken = userService.becomeSeller(userId);
        User user = userService.getById(userId);
        if (user != null) {
            user.setPassword(null);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("token", newToken);
        result.put("user", user);

        return Result.success(result);
    }
}
