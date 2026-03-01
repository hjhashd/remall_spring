package com.remall.vo;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SellerDashboardVO {
    private Integer totalProducts;
    private Integer onSaleProducts;
    private Integer pendingProducts;
    private Integer totalOrders;
    private Integer pendingShipOrders;
    private BigDecimal totalRevenue;
    private BigDecimal monthRevenue;
}
