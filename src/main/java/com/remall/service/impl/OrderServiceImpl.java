package com.remall.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.dto.OrderCreateDTO;
import com.remall.entity.Cart;
import com.remall.entity.Order;
import com.remall.entity.OrderItem;
import com.remall.entity.Product;
import com.remall.mapper.CartMapper;
import com.remall.mapper.OrderItemMapper;
import com.remall.mapper.OrderMapper;
import com.remall.mapper.ProductMapper;
import com.remall.mapper.UserAddressMapper;
import com.remall.service.OrderService;
import com.remall.vo.OrderItemVO;
import com.remall.vo.OrderVO;
import com.remall.entity.ChatMessage;
import com.remall.entity.UserChat;
import com.remall.service.ChatService;
import com.remall.websocket.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final OrderItemMapper orderItemMapper;
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final UserAddressMapper userAddressMapper;
    private final ChatService chatService;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final com.remall.mapper.AfterSaleMapper afterSaleMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createOrder(Long userId, OrderCreateDTO orderCreateDTO) {
        // 1. Get selected cart items
        List<Cart> cartItems = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getIsSelected, true));

        if (cartItems.isEmpty()) {
            throw new RuntimeException("No items selected in cart");
        }

        // 2. Map products for price/stock check
        List<Long> productIds = cartItems.stream().map(Cart::getProductId).collect(Collectors.toList());
        List<Product> products = productMapper.selectBatchIds(productIds);
        Map<Long, Product> productMap = products.stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        // Group by seller (Split orders by seller)
        Map<Long, List<Cart>> sellerItemsMap = cartItems.stream()
                .filter(item -> productMap.containsKey(item.getProductId()))
                .collect(Collectors.groupingBy(item -> productMap.get(item.getProductId()).getSellerId()));

        List<String> createdOrderIds = new ArrayList<>();

        for (Map.Entry<Long, List<Cart>> entry : sellerItemsMap.entrySet()) {
            Long sellerId = entry.getKey();
            List<Cart> items = entry.getValue();

            // Calculate total
            BigDecimal totalAmount = BigDecimal.ZERO;
            List<OrderItem> orderItems = new ArrayList<>();

            String orderId = IdUtil.getSnowflakeNextIdStr(); // using Hutool or similar

            for (Cart item : items) {
                Product product = productMap.get(item.getProductId());

                // Check stock
                if (product.getStock() < item.getQuantity()) {
                    throw new RuntimeException("Insufficient stock for product: " + product.getName());
                }

                // Create Order Item
                OrderItem orderItem = new OrderItem();
                orderItem.setOrderId(orderId);
                orderItem.setProductId(product.getProductId());
                orderItem.setProductName(product.getName());
                orderItem.setProductImage(product.getMainImage());
                orderItem.setQuantity(item.getQuantity());
                orderItem.setUnitPrice(product.getPrice());
                orderItem.setTotalPrice(product.getPrice().multiply(new BigDecimal(item.getQuantity())));
                orderItem.setConditionLevel(product.getConditionLevel());
                orderItem.setItemStatus(0); // Normal
                orderItem.setCreatedAt(LocalDateTime.now());
                orderItem.setUpdatedAt(LocalDateTime.now());

                orderItems.add(orderItem);
                totalAmount = totalAmount.add(orderItem.getTotalPrice());

                // Deduct stock
                product.setStock(product.getStock() - item.getQuantity());
                productMapper.updateById(product);
            }

            // Create Order
            Order order = new Order();
            order.setOrderId(orderId);
            order.setUserId(userId);
            order.setSellerId(sellerId);
            order.setTotalAmount(totalAmount);
            order.setStatus(0); // Pending Payment
            // Map payment method code to string
            String paymentMethodCode = orderCreateDTO.getPaymentMethod();
            if ("1".equals(paymentMethodCode)) {
                order.setPaymentMethod("wechat");
            } else if ("2".equals(paymentMethodCode)) {
                order.setPaymentMethod("alipay");
            } else {
                order.setPaymentMethod(paymentMethodCode); // Fallback or balance
            }
            order.setUserRemark(orderCreateDTO.getUserRemark());
            // Address info
            if (orderCreateDTO.getAddressId() != null) {
                com.remall.entity.UserAddress address = userAddressMapper.selectById(orderCreateDTO.getAddressId());
                if (address != null) {
                    order.setShippingAddressId(orderCreateDTO.getAddressId());
                    order.setReceiverName(address.getReceiverName());
                    order.setReceiverPhone(address.getReceiverPhone());
                    order.setShippingAddress(address.getProvince() + address.getCity() + address.getDistrict() + " "
                            + address.getDetailAddress());
                } else {
                    throw new RuntimeException("Invalid address ID");
                }
            } else {
                order.setReceiverName(orderCreateDTO.getReceiverName());
                order.setReceiverPhone(orderCreateDTO.getReceiverPhone());
                order.setShippingAddress(orderCreateDTO.getShippingAddress());
            }
            order.setCreatedAt(LocalDateTime.now());
            order.setUpdatedAt(LocalDateTime.now());

            this.save(order);
            for (OrderItem oi : orderItems) {
                orderItemMapper.insert(oi);
            }

            createdOrderIds.add(orderId);
        }

        // 3. Remove from cart
        List<Integer> cartIds = cartItems.stream().map(Cart::getCartId).collect(Collectors.toList());
        if (!cartIds.isEmpty()) {
            cartMapper.delete(new LambdaQueryWrapper<Cart>().in(Cart::getCartId, cartIds));
        }

        // Return first order ID for redirection
        return createdOrderIds.isEmpty() ? null : createdOrderIds.get(0);
    }

    @Override
    public Page<OrderVO> listMyOrders(Long userId, Integer status, int page, int size) {
        Page<Order> orderPage = new Page<>(page, size);
        LambdaQueryWrapper<Order> query = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreatedAt);

        if (status != null && status != -1) { // -1 for All
            query.eq(Order::getStatus, status);
        }

        this.page(orderPage, query);

        // Convert to VO
        Page<OrderVO> resultPage = new Page<>();
        BeanUtils.copyProperties(orderPage, resultPage, "records");

        List<OrderVO> vos = orderPage.getRecords().stream().map(order -> {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setStatusText(getStatusText(order.getStatus()));

            // For list, maybe we only show the first item image or basic info
            // Fetch items
            List<OrderItem> items = orderItemMapper
                    .selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getOrderId()));
            List<OrderItemVO> itemVOs = items.stream().map(item -> {
                OrderItemVO itemVO = new OrderItemVO();
                BeanUtils.copyProperties(item, itemVO);
                return itemVO;
            }).collect(Collectors.toList());
            vo.setItems(itemVOs);

            return vo;
        }).collect(Collectors.toList());

        resultPage.setRecords(vos);
        resultPage.setRecords(vos);
        return resultPage;
    }

    @Override
    public Page<OrderVO> listSellerOrders(Long sellerId, Integer status, int page, int size) {
        Page<Order> orderPage = new Page<>(page, size);
        LambdaQueryWrapper<Order> query = new LambdaQueryWrapper<Order>()
                .eq(Order::getSellerId, sellerId)
                .orderByDesc(Order::getCreatedAt);

        if (status != null && status != -1) { // -1 for All
            query.eq(Order::getStatus, status);
        }

        this.page(orderPage, query);

        // Convert to VO
        Page<OrderVO> resultPage = new Page<>();
        BeanUtils.copyProperties(orderPage, resultPage, "records");

        List<OrderVO> vos = orderPage.getRecords().stream().map(order -> {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setStatusText(getStatusText(order.getStatus()));

            List<OrderItem> items = orderItemMapper
                    .selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getOrderId()));
            List<OrderItemVO> itemVOs = items.stream().map(item -> {
                OrderItemVO itemVO = new OrderItemVO();
                BeanUtils.copyProperties(item, itemVO);
                return itemVO;
            }).collect(Collectors.toList());
            vo.setItems(itemVOs);

            return vo;
        }).collect(Collectors.toList());

        resultPage.setRecords(vos);
        return resultPage;
    }

    @Override
    public void payOrder(Long userId, String orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (order.getStatus() != 0) {
            throw new RuntimeException("Order status is not Pending Payment");
        }

        order.setStatus(1); // Paid / Unshipped
        order.setPaidAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        this.updateById(order);

        // Notify Seller via WebSocket
        try {
            Long sellerId = order.getSellerId();
            if (sellerId != null) {
                // Determine Chat ID
                UserChat chat = chatService.getOrCreateChat(userId, sellerId);
                String notificationContent = "订单已支付，请尽快发货。订单号：" + orderId;
                // Message Type 3 = System Notification / Order Update
                ChatMessage msg = chatService.sendMessage(chat.getChatId(), userId, notificationContent, 3, null);

                // Push to Seller
                chatWebSocketHandler.pushMessage(sellerId, msg);
            }
        } catch (Exception e) {
            log.error("Failed to send order notification", e);
        }
    }

    @Override
    public void shipOrder(String orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (order.getStatus() != 1) {
            throw new RuntimeException("Order status is not suitable for shipping (Must be Paid)");
        }

        order.setStatus(2); // Shipped / To Be Received
        order.setShippedAt(LocalDateTime.now());
        order.setShippingCompany("SF Express"); // Mock
        order.setTrackingNumber("SF" + System.currentTimeMillis() + RandomUtil.randomNumbers(4)); // Mock Tracking
                                                                                                  // Number
        order.setLogisticsStatus("In Transit");
        order.setUpdatedAt(LocalDateTime.now());
        this.updateById(order);

        // Notify Buyer via WebSocket
        try {
            Long sellerId = order.getSellerId();
            Long buyerId = order.getUserId();
            if (sellerId != null && buyerId != null) {
                UserChat chat = chatService.getOrCreateChat(sellerId, buyerId);
                String notificationContent = "您的订单已发货，物流单号：" + order.getTrackingNumber() + "。订单号：" + orderId;
                // Message Type 3 = System Notification
                ChatMessage msg = chatService.sendMessage(chat.getChatId(), sellerId, notificationContent, 3, null);

                // Push to Buyer
                chatWebSocketHandler.pushMessage(buyerId, msg);
            }
        } catch (Exception e) {
            log.error("Failed to send shipment notification", e);
        }
    }

    @Override
    public void receiveOrder(Long userId, String orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (order.getStatus() != 2) {
            throw new RuntimeException("Order status is not suitable for receiving (Must be Shipped)");
        }

        order.setStatus(3); // Completed
        order.setReceivedAt(LocalDateTime.now());
        order.setCompletedAt(LocalDateTime.now());
        order.setLogisticsStatus("Delivered");
        order.setUpdatedAt(LocalDateTime.now());
        this.updateById(order);
    }

    @Override
    public void remindShipment(Long userId, String orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (order.getStatus() != 1) { // Must be Paid/Unshipped
            throw new RuntimeException("Can only remind shipment for paid orders");
        }

        try {
            Long sellerId = order.getSellerId();
            if (sellerId != null) {
                UserChat chat = chatService.getOrCreateChat(userId, sellerId);
                String notificationContent = "买家催促发货！请尽快处理。订单号：" + orderId;
                // Message Type 3 = System Notification
                ChatMessage msg = chatService.sendMessage(chat.getChatId(), userId, notificationContent, 3, null);

                chatWebSocketHandler.pushMessage(sellerId, msg);
            }
        } catch (Exception e) {
            log.error("Failed to send shipment reminder", e);
            throw new RuntimeException("Failed to send reminder");
        }
    }

    @Override
    public void cancelOrder(Long userId, String orderId) {
        Order order = this.getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new RuntimeException("Order not found");
        }
        if (order.getStatus() != 0) {
            throw new RuntimeException("Can only cancel pending orders");
        }

        order.setStatus(4); // Cancelled
        order.setCancelledAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        this.updateById(order);

        // Restore stock
        List<OrderItem> orderItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));

        for (OrderItem item : orderItems) {
            Product product = productMapper.selectById(item.getProductId());
            if (product != null) {
                product.setStock(product.getStock() + item.getQuantity());
                productMapper.updateById(product);
            }
        }
    }

    @Override
    public OrderVO getOrderDetail(Long userId, String orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found");
        }
        if (!order.getUserId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }

        OrderVO vo = new OrderVO();
        BeanUtils.copyProperties(order, vo);
        vo.setStatusText(getStatusText(order.getStatus()));

        List<OrderItem> items = orderItemMapper
                .selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        List<OrderItemVO> itemVOs = items.stream().map(item -> {
            OrderItemVO itemVO = new OrderItemVO();
            BeanUtils.copyProperties(item, itemVO);

            // 查询关联售后信息
            com.remall.entity.AfterSale afterSale = afterSaleMapper
                    .selectOne(new LambdaQueryWrapper<com.remall.entity.AfterSale>()
                            .eq(com.remall.entity.AfterSale::getOrderItemId, item.getItemId())
                            .orderByDesc(com.remall.entity.AfterSale::getCreatedAt)
                            .last("LIMIT 1"));
            if (afterSale != null) {
                itemVO.setAfterSaleId(afterSale.getAfterSaleId());
                itemVO.setAfterSaleStatus(afterSale.getStatus());
            }

            return itemVO;
        }).collect(Collectors.toList());

        vo.setItems(itemVOs);
        return vo;
    }

    private String getStatusText(Integer status) {
        switch (status) {
            case 0:
                return "待付款";
            case 1:
                return "待发货";
            case 2:
                return "待收货";
            case 3:
                return "已完成";
            case 4:
                return "已取消";
            case 5:
                return "售后中";
            case 6:
                return "已退款";
            default:
                return "未知状态";
        }
    }
}
