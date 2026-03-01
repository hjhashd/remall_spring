package com.remall.service;

import com.remall.dto.ReviewAppendDTO;
import com.remall.dto.ReviewCreateDTO;
import com.remall.dto.ReviewReplyDTO;
import com.remall.vo.ReviewVO;

import java.util.List;

public interface ReviewService {

    Integer createReview(Long userId, ReviewCreateDTO dto);

    Integer appendReview(Long userId, ReviewAppendDTO dto);

    Integer replyReview(Long sellerId, ReviewReplyDTO dto);

    List<ReviewVO> getProductReviews(Long productId);

    List<ReviewVO> getMyReviews(Long userId);

    void deleteReview(Long userId, Integer reviewId);

    Integer getReviewIdByOrderItemId(Long userId, Integer orderItemId);
}
