package com.remall.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.remall.common.result.Result;
import com.remall.common.context.UserContext;
import com.remall.entity.BalanceLog;
import com.remall.service.BalanceLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallet")
@RequiredArgsConstructor
@Tag(name = "钱包业务")
public class WalletController {

    private final BalanceLogService balanceLogService;

    @GetMapping("/logs")
    @Operation(summary = "获取当前用户余额变动流水")
    public Result<Page<BalanceLog>> getBalanceLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = UserContext.getUserId();
        return Result.success(balanceLogService.getLogs(userId, page, size));
    }
}
