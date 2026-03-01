package com.remall.controller;

import com.remall.entity.AIReviewSummary;
import com.remall.service.AIReviewService;
import com.remall.common.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai/review")
@RequiredArgsConstructor
@com.remall.common.annotation.AnonymousAccess
public class AIReviewController {

    private final AIReviewService aiReviewService;

    @GetMapping("/summary/{productId}")
    public Result<AIReviewSummary> getSummary(@PathVariable Long productId) {
        AIReviewSummary summary = aiReviewService.getOrGenerateSummary(productId);
        if (summary == null) {
            return Result.failed("暂无评价摘要");
        }
        return Result.success(summary);
    }

    @PostMapping("/summary/batch")
    public Result<List<AIReviewSummary>> getBatchSummaries(@RequestBody List<Long> productIds) {
        return Result.success(aiReviewService.getBatchSummaries(productIds));
    }

    @PostMapping("/summary/refresh/{productId}")
    public Result<AIReviewSummary> refreshSummary(@PathVariable Long productId) {
        return Result.success(aiReviewService.regenerateSummary(productId));
    }
}
