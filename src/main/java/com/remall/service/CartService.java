package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.dto.CartDTO;
import com.remall.entity.Cart;
import com.remall.vo.CartVO;

import java.util.List;

public interface CartService extends IService<Cart> {

    /**
     * Add product to cart
     * 
     * @param userId  Current user ID
     * @param cartDTO Product info
     */
    void add(Long userId, CartDTO cartDTO);

    /**
     * Get user cart list
     * 
     * @param userId Current user ID
     * @return List of CartVO
     */
    List<CartVO> list(Long userId);

    /**
     * Update cart item quantity or selection
     * 
     * @param userId  Current user ID
     * @param cartDTO Updated info
     */
    void update(Long userId, CartDTO cartDTO);

    /**
     * Remove items from cart
     * 
     * @param userId     Current user ID
     * @param productIds List of product IDs to remove
     */
    void remove(Long userId, List<Long> productIds);

    /**
     * Get cart item count
     * 
     * @param userId Current user ID
     * @return Total count
     */
    Integer count(Long userId);
}
