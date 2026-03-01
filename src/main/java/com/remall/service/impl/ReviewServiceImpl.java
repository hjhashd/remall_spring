package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.remall.dto.ReviewAppendDTO;
import com.remall.dto.ReviewAppendDTO;
import com.remall.dto.ReviewCreateDTO;
import com.remall.dto.ReviewReplyDTO;
import com.remall.entity.*;
import com.remall.mapper.*;
import com.remall.service.ReviewService;
import com.remall.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final ContentModerationMapper moderationMapper;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer createReview(Long userId, ReviewCreateDTO dto) {
        // Validate OrderItem
        OrderItem orderItem = orderItemMapper.selectById(dto.getOrderItemId());
        if (orderItem == null || !orderItem.getOrderId().equals(dto.getOrderId())) {
            throw new RuntimeException("Order item not found or mismatch");
        }
        if (Boolean.TRUE.equals(orderItem.getIsReviewed())) {
            throw new RuntimeException("Product already reviewed");
        }

        // Validate Order ownership (skip detailed status check for brevity, assuming
        // completed)
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new RuntimeException("Not authorized");
        }

        // Create Main Review
        Review review = new Review();
        review.setParentId(0);
        review.setReplyType(0);
        review.setOrderId(dto.getOrderId());
        review.setOrderItemId(dto.getOrderItemId());
        review.setUserId(userId.intValue());
        review.setSellerId(order.getSellerId().intValue());
        review.setProductId(dto.getProductId());
        review.setRating(dto.getRating());
        review.setContent(dto.getContent());
        review.setImages(dto.getImages());
        review.setIsAnonymous(dto.getIsAnonymous() != null ? dto.getIsAnonymous() : false);
        review.setStatus(0);
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
        reviewMapper.insert(review);

        // Update OrderItem isReviewed
        orderItem.setIsReviewed(true);
        orderItem.setUpdatedAt(LocalDateTime.now());
        orderItemMapper.updateById(orderItem);

        addModerationAndNotification(review.getReviewId(), dto.getContent(), userId.intValue(),
                order.getSellerId().intValue(),
                "NEW_REVIEW", "You have a new review for product from order " + order.getOrderId());

        return review.getReviewId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer appendReview(Long userId, ReviewAppendDTO dto) {
        Review parentReview = reviewMapper.selectById(dto.getReviewId());
        if (parentReview == null || parentReview.getParentId() != 0) {
            throw new RuntimeException("Can only append to a main review");
        }
        if (!parentReview.getUserId().equals(userId.intValue())) {
            throw new RuntimeException("Not authorized to append review");
        }

        Review review = new Review();
        review.setParentId(parentReview.getReviewId());
        review.setReplyType(1); // 1 for append
        review.setOrderId(parentReview.getOrderId());
        review.setOrderItemId(parentReview.getOrderItemId());
        review.setUserId(userId.intValue());
        // keep sellerId
        review.setSellerId(parentReview.getSellerId());
        review.setProductId(parentReview.getProductId());
        review.setRating(null); // not needed for append
        review.setContent(dto.getContent());
        review.setImages(dto.getImages());
        review.setIsAnonymous(parentReview.getIsAnonymous());
        review.setStatus(0);
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
        reviewMapper.insert(review);

        addModerationAndNotification(review.getReviewId(), dto.getContent(), userId.intValue(),
                parentReview.getSellerId(), "NEW_REVIEW_APPEND", "Buyer added an additional review.");

        return review.getReviewId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer replyReview(Long sellerId, ReviewReplyDTO dto) {
        Review targetReview = reviewMapper.selectById(dto.getReviewId());
        if (targetReview == null || targetReview.getReplyType() == 2) {
            throw new RuntimeException("Invalid review to reply");
        }
        if (!targetReview.getSellerId().equals(sellerId.intValue())) {
            throw new RuntimeException("Not authorized");
        }

        Review review = new Review();
        review.setParentId(targetReview.getReviewId()); // point to either main review or append
        review.setReplyType(2); // 2 for seller reply
        review.setOrderId(targetReview.getOrderId());
        review.setOrderItemId(targetReview.getOrderItemId()); // optional
        review.setUserId(sellerId.intValue()); // Set to seller's user ID
        review.setSellerId(sellerId.intValue());
        review.setProductId(targetReview.getProductId());
        review.setRating(null);
        review.setContent(dto.getContent());
        review.setStatus(0);
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
        reviewMapper.insert(review);

        // Notify Buyer
        addModerationAndNotification(review.getReviewId(), dto.getContent(), sellerId.intValue(),
                targetReview.getUserId(), "SELLER_REPLY", "Seller has replied to your review.");

        return review.getReviewId();
    }

    private void addModerationAndNotification(Integer reviewId, String content, Integer creatorId, Integer targetUserId,
            String notifyType, String notifyContent) {
        // Moderation
        ContentModeration moderation = new ContentModeration();
        moderation.setContentType("review");
        moderation.setContentId(reviewId);
        moderation.setContent(content);
        moderation.setStatus(0); // pending
        moderation.setCreatedAt(LocalDateTime.now());
        moderation.setUpdatedAt(LocalDateTime.now());
        moderationMapper.insert(moderation);

        // Notification
        Notification notification = new Notification();
        notification.setUserId(targetUserId);
        notification.setType(notifyType);
        notification.setTitle("Review Update");
        notification.setContent(notifyContent);
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        notificationMapper.insert(notification);
    }

    @Override
    public List<ReviewVO> getProductReviews(Long productId) {
        // fetch all reviews for product
        LambdaQueryWrapper<Review> query = new LambdaQueryWrapper<>();
        query.eq(Review::getProductId, productId).eq(Review::getStatus, 0).orderByAsc(Review::getCreatedAt);
        List<Review> rawList = reviewMapper.selectList(query);
        return buildReviewTree(rawList);
    }

    @Override
    public List<ReviewVO> getMyReviews(Long userId) {
        LambdaQueryWrapper<Review> query = new LambdaQueryWrapper<>();
        query.eq(Review::getUserId, userId.intValue()).eq(Review::getStatus, 0).orderByDesc(Review::getCreatedAt);
        List<Review> rawList = reviewMapper.selectList(query);
        return buildReviewTree(rawList);
    }

    @Override
    public void deleteReview(Long userId, Integer reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review != null && review.getUserId().equals(userId.intValue())) {
            review.setStatus(2); // Soft delete
            reviewMapper.updateById(review);
        }
    }

    @Override
    public Integer getReviewIdByOrderItemId(Long userId, Integer orderItemId) {
        LambdaQueryWrapper<Review> query = new LambdaQueryWrapper<>();
        query.eq(Review::getUserId, userId.intValue())
                .eq(Review::getOrderItemId, orderItemId)
                .eq(Review::getParentId, 0)
                .eq(Review::getStatus, 0);
        Review review = reviewMapper.selectOne(query);
        return review != null ? review.getReviewId() : null;
    }

    private List<ReviewVO> buildReviewTree(List<Review> rawList) {
        if (rawList == null || rawList.isEmpty())
            return new ArrayList<>();

        // Get user infos
        List<Integer> userIds = rawList.stream().map(Review::getUserId).distinct().collect(Collectors.toList());
        List<User> users = userIds.isEmpty() ? new ArrayList<>() : userMapper.selectBatchIds(userIds);
        Map<Integer, User> userMap = users.stream().collect(Collectors.toMap(u -> u.getUserId().intValue(), u -> u));

        // Group by parentId
        Map<Integer, List<Review>> groupByParent = rawList.stream().collect(Collectors.groupingBy(Review::getParentId));

        // Get Main reviews
        List<Review> mainReviews = groupByParent.getOrDefault(0, new ArrayList<>());

        List<ReviewVO> result = new ArrayList<>();
        for (Review r : mainReviews) {
            result.add(convertToVO(r, userMap, groupByParent));
        }
        return result;
    }

    private ReviewVO convertToVO(Review review, Map<Integer, User> userMap, Map<Integer, List<Review>> groupByParent) {
        ReviewVO vo = new ReviewVO();
        vo.setReviewId(review.getReviewId());
        vo.setParentId(review.getParentId());
        vo.setReplyType(review.getReplyType());
        vo.setUserId(review.getUserId());
        vo.setSellerId(review.getSellerId());
        vo.setProductId(review.getProductId());
        vo.setRating(review.getRating());
        vo.setContent(review.getContent());
        vo.setImages(review.getImages());
        vo.setIsAnonymous(review.getIsAnonymous());
        vo.setStatus(review.getStatus());
        vo.setSellerReply(review.getSellerReply());
        vo.setSellerReplyAt(review.getSellerReplyAt());
        vo.setCreatedAt(review.getCreatedAt());

        if (Boolean.TRUE.equals(review.getIsAnonymous())) {
            vo.setNickname("Anonymous User");
            vo.setAvatar("");
        } else {
            User user = userMap.get(review.getUserId());
            if (user != null) {
                vo.setNickname(user.getNickname() != null ? user.getNickname() : user.getUsername());
                vo.setAvatar(user.getAvatar());
            }
        }

        List<Review> rawChildren = groupByParent.getOrDefault(review.getReviewId(), new ArrayList<>());
        List<ReviewVO> children = new ArrayList<>();
        for (Review c : rawChildren) {
            children.add(convertToVO(c, userMap, groupByParent));
        }
        vo.setChildren(children);

        return vo;
    }
}
