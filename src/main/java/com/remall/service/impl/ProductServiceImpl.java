package com.remall.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.common.context.UserContext; // Key Import: Our custom context
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.remall.common.result.PageResult;
import com.remall.dto.ProductDTO;
import com.remall.entity.Category;
import com.remall.entity.Product;
import com.remall.entity.User;
import com.remall.entity.UserFavorite;
import com.remall.mapper.CategoryMapper;
import com.remall.mapper.ProductMapper;
import com.remall.mapper.UserFavoriteMapper;
import com.remall.mapper.UserMapper;
import com.remall.service.ProductService;
import com.remall.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    private final UserFavoriteMapper userFavoriteMapper;
    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;

    /**
     * Demonstrate how to get current user info with UserContext.getUserId()
     */
    @Override
    public Product create(ProductDTO productDTO) {
        // 1. Get Current User ID (This is the "Spring Security Context" equivalent for
        // us)
        Long currentUserId = UserContext.getUserId();

        if (currentUserId == null) {
            // This should be caught by Interceptor, but good for safety
            throw new RuntimeException("Please login first");
        }

        // 2. Map DTO -> Entity
        Product product = new Product();
        BeanUtil.copyProperties(productDTO, product);

        // 3. Set Audit Fields (Seller = Current User)
        product.setSellerId(currentUserId);
        product.setStatus(1); // Default to Active for now
        product.setViewCount(0);
        product.setLikeCount(0);
        product.setIsDeleted(0);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());

        // 4. Save to DB
        this.save(product);

        return product;
    }

    @Override
    public PageResult<ProductVO> page(int pageNum, int pageSize) {
        Page<Product> page = new Page<>(pageNum, pageSize);
        this.lambdaQuery()
                .eq(Product::getIsDeleted, 0)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreatedAt)
                .page(page);

        // Get current user ID (null if not logged in)
        Long userId = UserContext.getUserId();

        // Get user's favorite product IDs (if logged in)
        final java.util.Set<Long> favoriteProductIds;
        if (userId != null) {
            java.util.List<UserFavorite> favorites = userFavoriteMapper.selectList(
                    new LambdaQueryWrapper<UserFavorite>()
                            .eq(UserFavorite::getUserId, userId));
            favoriteProductIds = favorites.stream()
                    .map(UserFavorite::getProductId)
                    .collect(java.util.stream.Collectors.toSet());
        } else {
            favoriteProductIds = new java.util.HashSet<>();
        }

        // Convert Product to ProductVO and set favorite status
        java.util.List<ProductVO> voList = page.getRecords().stream().map(product -> {
            ProductVO vo = new ProductVO();
            BeanUtil.copyProperties(product, vo);
            vo.setIsFavorite(favoriteProductIds.contains(product.getProductId()));
            return vo;
        }).collect(java.util.stream.Collectors.toList());

        return PageResult.restPage(voList, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    @Override
    public ProductVO getDetail(Long id) {
        Product product = this.getById(id);
        if (product == null) {
            throw new RuntimeException("Product not found");
        }

        // Increment view count (Simple implementation)
        product.setViewCount(product.getViewCount() + 1);
        this.updateById(product);

        // Convert to VO
        ProductVO vo = new ProductVO();
        BeanUtil.copyProperties(product, vo);

        // Get Seller Info
        if (product.getSellerId() != null) {
            User seller = userMapper.selectById(product.getSellerId());
            if (seller != null) {
                // Assuming User has username/nickname and avatar.
                // We checked User.java in step 181. It has username. No avatar field seen?
                // Let's assume username for now.
                // If User entity doesn't have avatar, we leave it null.
                vo.setSellerName(seller.getUsername());
                // vo.setSellerAvatar(seller.getAvatar()); // If exists
            }
        }

        // Get Category Name
        if (product.getCategoryId() != null) {
            Category category = categoryMapper.selectById(product.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        // Check Favorite Status
        try {
            Long userId = UserContext.getUserId();
            if (userId != null) {
                Long count = userFavoriteMapper.selectCount(new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getProductId, id));
                vo.setIsFavorite(count > 0);
            } else {
                vo.setIsFavorite(false);
            }
        } catch (Exception e) {
            // Context might throw if not logged in or null
            vo.setIsFavorite(false);
        }

        return vo;
    }

    @Override
    public void toggleFavorite(Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("Please login first");
        }

        UserFavorite favorite = userFavoriteMapper.selectOne(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getProductId, id));

        if (favorite != null) {
            // Unlike
            userFavoriteMapper.deleteById(favorite.getFavoriteId());
            // Decrement product like count
            Product product = this.getById(id);
            if (product != null && product.getLikeCount() > 0) {
                product.setLikeCount(product.getLikeCount() - 1);
                this.updateById(product);
            }
        } else {
            // Like
            favorite = new UserFavorite();
            favorite.setUserId(userId);
            favorite.setProductId(id);
            favorite.setCreatedAt(LocalDateTime.now());
            userFavoriteMapper.insert(favorite);

            // Increment product like count
            Product product = this.getById(id);
            if (product != null) {
                product.setLikeCount(product.getLikeCount() + 1);
                this.updateById(product);
            }
        }
    }

    @Override
    public PageResult<Product> getFavorites(int pageNum, int pageSize) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("Please login first");
        }

        // 1. Paging query favorites
        Page<UserFavorite> favoritePage = new Page<>(pageNum, pageSize);
        userFavoriteMapper.selectPage(favoritePage, new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .orderByDesc(UserFavorite::getCreatedAt));

        if (favoritePage.getRecords().isEmpty()) {
            return PageResult.restPage(java.util.Collections.emptyList(), pageNum, pageSize, favoritePage.getTotal());
        }

        // 2. Extract product IDs
        java.util.List<Long> productIds = favoritePage.getRecords().stream()
                .map(UserFavorite::getProductId)
                .collect(java.util.stream.Collectors.toList());

        // 3. Batch query products
        java.util.List<Product> products = this.listByIds(productIds);

        // 4. Sort products to match favorite order (optional but nice)
        // Since listByIds might not preserve order, we can reorder if strictly needed.
        // For now, let's return as is or map back.
        // A simple way is to build a map.
        java.util.Map<Long, Product> productMap = products.stream()
                .collect(java.util.stream.Collectors.toMap(Product::getProductId, p -> p));

        java.util.List<Product> sortedProducts = new java.util.ArrayList<>();
        for (Long pid : productIds) {
            if (productMap.containsKey(pid)) {
                sortedProducts.add(productMap.get(pid));
            }
        }

        return PageResult.restPage(sortedProducts, (int) favoritePage.getCurrent(), (int) favoritePage.getSize(),
                favoritePage.getTotal());
    }
}
