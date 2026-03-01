package com.remall.service.impl;

import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.entity.AIReviewSummary;
import com.remall.entity.Product;
import com.remall.entity.Review;
import com.remall.mapper.AIReviewSummaryMapper;
import com.remall.mapper.ProductMapper;
import com.remall.mapper.ReviewMapper;
import com.remall.service.AIReviewService;
import com.remall.service.GoogleGeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIReviewServiceImpl extends ServiceImpl<AIReviewSummaryMapper, AIReviewSummary>
        implements AIReviewService {

    private final ProductMapper productMapper;
    private final ReviewMapper reviewMapper;
    private final GoogleGeminiService googleGeminiService;

    @Override
    public AIReviewSummary getOrGenerateSummary(Long productId) {
        // 先查出当前正常状态的主评价数量
        long currentReviewCount = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getProductId, productId)
                .eq(Review::getStatus, 0)
                .and(q -> q.eq(Review::getReplyType, 0).or().isNull(Review::getReplyType)));

        // 1. 空评论不请求大模型
        if (currentReviewCount == 0) {
            return null;
        }

        AIReviewSummary existing = getOne(new LambdaQueryWrapper<AIReviewSummary>()
                .eq(AIReviewSummary::getProductId, productId));

        if (existing != null) {
            // 2. 有缓存且评论数一致，直接返回缓存（不触发重复请求）
            if (existing.getTotalReviews() != null && existing.getTotalReviews().intValue() == currentReviewCount) {
                return existing;
            }
            // 评论数变化了，说明有新评论或删除了评论，放行向下重新生成
        }

        return regenerateSummary(productId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AIReviewSummary regenerateSummary(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getProductId, productId)
                .eq(Review::getStatus, 0)
                .and(q -> q.eq(Review::getReplyType, 0).or().isNull(Review::getReplyType))); // 只查询主评价（兼容旧数据reply_type为null的情况）

        if (reviews.isEmpty()) {
            return null; // No reviews, no summary
        }

        List<JSONObject> reviewData = reviews.stream().map(r -> {
            JSONObject obj = new JSONObject();
            obj.set("rating", r.getRating());
            obj.set("content", r.getContent());
            return obj;
        }).collect(Collectors.toList());

        String reviewsJson = JSONUtil.toJsonStr(reviewData);

        String jsonResult = googleGeminiService.generateReviewSummary(product.getName(), reviewsJson);
        if (jsonResult == null) {
            throw new RuntimeException("生成评价摘要失败");
        }

        try {
            JSONObject aiResponse = JSONUtil.parseObj(jsonResult);
            AIReviewSummary summary = new AIReviewSummary();
            summary.setProductId(productId);
            summary.setOverallRating(aiResponse.getDouble("overallRating"));
            summary.setSummary(aiResponse.getStr("summary"));
            summary.setPros(aiResponse.getBeanList("pros", String.class));
            summary.setCons(aiResponse.getBeanList("cons", String.class));
            summary.setPurchaseAdvice(aiResponse.getStr("purchaseAdvice"));
            summary.setTags(aiResponse.getBeanList("tags", String.class));
            summary.setTotalReviews(reviews.size());

            // Remove existing
            remove(new LambdaQueryWrapper<AIReviewSummary>().eq(AIReviewSummary::getProductId, productId));
            // Save new
            save(summary);
            return summary;
        } catch (Exception e) {
            log.error("Failed to parse AI review summary response: {}", jsonResult, e);
            throw new RuntimeException("解析评价摘要失败");
        }
    }

    @Override
    public List<AIReviewSummary> getBatchSummaries(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty())
            return List.of();
        return list(new LambdaQueryWrapper<AIReviewSummary>().in(AIReviewSummary::getProductId, productIds));
    }

    @Override
    public void clearSummaryCache(Long productId) {
        remove(new LambdaQueryWrapper<AIReviewSummary>().eq(AIReviewSummary::getProductId, productId));
    }
}
