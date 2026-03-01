package com.remall.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.dto.OrderCreateDTO;
import com.remall.entity.Order;
import com.remall.vo.OrderVO;

public interface OrderService extends IService<Order> {

    /**
     * Create Order from Cart
     * 
     * @param userId         Current User ID
     * @param orderCreateDTO Order details
     * @return Order ID
     */
    String createOrder(Long userId, OrderCreateDTO orderCreateDTO);

    /**
     * Pay Order (Mock)
     * 
     * @param userId  Current User ID
     * @param orderId Order ID
     */
    void payOrder(Long userId, String orderId);

    /**
     * Ship Order
     *
     * @param orderId Order ID
     */
    void shipOrder(String orderId);

    /**
     * Receive Order
     *
     * @param userId  Current User ID
     * @param orderId Order ID
     */
    void receiveOrder(Long userId, String orderId);

    /**
     * Remind Shipment
     *
     * @param userId  Current User ID
     * @param orderId Order ID
     */
    void remindShipment(Long userId, String orderId);

    /**
     * Cancel Order
     * 
     * @param userId  Current User ID
     * @param orderId Order ID
     */
    void cancelOrder(Long userId, String orderId);

    /**
     * Get Order Detail
     * 
     * @param userId  Current User ID
     * @param orderId Order ID
     * @return OrderVO
     */
    OrderVO getOrderDetail(Long userId, String orderId);

    /**
     * Get My Orders
     * 
     * @param userId Current User ID
     * @param status Order Status (optional)
     * @param page   Page number
     * @param size   Page size
     * @return Page of OrderVO
     */
    Page<OrderVO> listMyOrders(Long userId, Integer status, int page, int size);

    /**
     * Get Seller Orders
     *
     * @param sellerId Current Seller ID
     * @param status   Order Status (optional)
     * @param page     Page number
     * @param size     Page size
     * @return Page of OrderVO
     */
    Page<OrderVO> listSellerOrders(Long sellerId, Integer status, int page, int size);
}
