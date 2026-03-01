package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.dto.CartDTO;
import com.remall.entity.Cart;
import com.remall.entity.Product;
import com.remall.mapper.CartMapper;
import com.remall.mapper.ProductMapper;
import com.remall.service.CartService;
import com.remall.vo.CartVO;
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
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    private final ProductMapper productMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, CartDTO cartDTO) {
        Long productId = cartDTO.getProductId();
        Integer quantity = cartDTO.getQuantity();

        // Check product existence
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new RuntimeException("Product not found");
        }

        // Check if item already exists in cart
        Cart existingCart = this.getOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, productId));

        if (existingCart != null) {
            // Update quantity
            existingCart.setQuantity(existingCart.getQuantity() + quantity);
            existingCart.setUpdatedAt(LocalDateTime.now());
            this.updateById(existingCart);
        } else {
            // Add new item
            Cart newCart = new Cart();
            newCart.setUserId(userId);
            newCart.setProductId(productId);
            newCart.setQuantity(quantity);
            newCart.setIsSelected(true); // Default selected
            newCart.setCreatedAt(LocalDateTime.now());
            newCart.setUpdatedAt(LocalDateTime.now());
            this.save(newCart);
        }
    }

    @Override
    public List<CartVO> list(Long userId) {
        // Get all cart items for user
        List<Cart> carts = this.list(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));

        if (carts.isEmpty()) {
            return new ArrayList<>();
        }

        // Get product details
        List<Long> productIds = carts.stream().map(Cart::getProductId).collect(Collectors.toList());
        List<Product> products = productMapper.selectBatchIds(productIds);
        Map<Long, Product> productMap = products.stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        // Convert to VO
        return carts.stream().map(cart -> {
            CartVO vo = new CartVO();
            BeanUtils.copyProperties(cart, vo);

            Product product = productMap.get(cart.getProductId());
            if (product != null) {
                vo.setProductName(product.getName());
                vo.setProductImage(product.getMainImage());
                vo.setPrice(product.getPrice());
                vo.setStock(product.getStock());
                vo.setTotalPrice(product.getPrice().multiply(new BigDecimal(cart.getQuantity())));
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void update(Long userId, CartDTO cartDTO) {
        Cart cart = this.getOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, cartDTO.getProductId()));

        if (cart == null) {
            throw new RuntimeException("Cart item not found");
        }

        if (cartDTO.getQuantity() != null) {
            cart.setQuantity(cartDTO.getQuantity());
        }

        if (cartDTO.getIsSelected() != null) {
            cart.setIsSelected(cartDTO.getIsSelected());
        }

        cart.setUpdatedAt(LocalDateTime.now());
        this.updateById(cart);
    }

    @Override
    public void remove(Long userId, List<Long> productIds) {
        this.remove(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .in(Cart::getProductId, productIds));
    }

    @Override
    public Integer count(Long userId) {
        return (int) this.count(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
    }
}
