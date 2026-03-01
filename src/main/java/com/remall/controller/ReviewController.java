package com.remall.controller;

import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.dto.ReviewAppendDTO;
import com.remall.dto.ReviewCreateDTO;
import com.remall.dto.ReviewReplyDTO;
import com.remall.service.ReviewService;
import com.remall.vo.ReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Review Controller")
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "Submit Main Review")
    @PostMapping("/review/create")
    public Result<Integer> createReview(@RequestBody @Validated ReviewCreateDTO dto) {
        Long userId = UserContext.getUserId();
        return Result.success(reviewService.createReview(userId, dto));
    }

    @Operation(summary = "Append Review")
    @PostMapping("/review/append")
    public Result<Integer> appendReview(@RequestBody @Validated ReviewAppendDTO dto) {
        Long userId = UserContext.getUserId();
        return Result.success(reviewService.appendReview(userId, dto));
    }

    @Operation(summary = "Seller Reply to Review")
    @PostMapping("/review/reply")
    public Result<Integer> replyReview(@RequestBody @Validated ReviewReplyDTO dto) {
        Long sellerId = UserContext.getUserId();
        return Result.success(reviewService.replyReview(sellerId, dto));
    }

    @Operation(summary = "Get Product Reviews")
    @GetMapping("/product/{productId}/reviews")
    public Result<List<ReviewVO>> getProductReviews(@PathVariable Long productId) {
        return Result.success(reviewService.getProductReviews(productId));
    }

    @Operation(summary = "Get My Reviews")
    @GetMapping("/review/my-list")
    public Result<List<ReviewVO>> getMyReviews() {
        Long userId = UserContext.getUserId();
        return Result.success(reviewService.getMyReviews(userId));
    }

    @Operation(summary = "Delete Review")
    @DeleteMapping("/review/{reviewId}")
    public Result<Void> deleteReview(@PathVariable Integer reviewId) {
        Long userId = UserContext.getUserId();
        reviewService.deleteReview(userId, reviewId);
        return Result.success();
    }

    @Operation(summary = "Get Review ID by OrderItem")
    @GetMapping("/review/get-id")
    public Result<Integer> getReviewIdByOrderItem(@RequestParam Integer orderItemId) {
        Long userId = UserContext.getUserId();
        return Result.success(reviewService.getReviewIdByOrderItemId(userId, orderItemId));
    }
}
