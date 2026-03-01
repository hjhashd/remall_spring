package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.entity.AIReviewSummary;

import java.util.List;

public interface AIReviewService extends IService<AIReviewSummary> {
    AIReviewSummary getOrGenerateSummary(Long productId);

    AIReviewSummary regenerateSummary(Long productId);

    List<AIReviewSummary> getBatchSummaries(List<Long> productIds);

    void clearSummaryCache(Long productId);
}
