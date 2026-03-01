package com.remall.service;

public interface PaymentService {
    void payByBalance(Long userId, String orderId);
}
