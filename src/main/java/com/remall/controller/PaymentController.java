package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Payment Controller")
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "Pay by Balance")
    @PostMapping("/pay_by_balance")
    public Result<Void> payByBalance(@RequestParam String orderId) {
        Long userId = UserContext.getUserId();
        paymentService.payByBalance(userId, orderId);
        return Result.success();
    }
}
