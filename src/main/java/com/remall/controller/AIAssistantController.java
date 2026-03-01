package com.remall.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.remall.dto.AIChatRequest;
import com.remall.dto.AIChatResponse;
import com.remall.entity.AIChatSession;
import com.remall.service.AIAssistantService;
import com.remall.common.result.Result;
import com.remall.common.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai/assistant")
@RequiredArgsConstructor
public class AIAssistantController {

    private final AIAssistantService aiAssistantService;

    @PostMapping("/chat")
    public Result<AIChatResponse> chat(@RequestBody AIChatRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // Unregistered users can use a proxy user ID or be rejected but prompt says
            // "未登录用户也可使用基础功能"
            // For now, give them id 0
            userId = 0L;
        }
        return Result.success(aiAssistantService.chat(userId, request));
    }

    @GetMapping("/sessions")
    public Result<List<AIChatSession>> getSessions() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.failed("未登录");
        }
        return Result.success(aiAssistantService.list(new LambdaQueryWrapper<AIChatSession>()
                .eq(AIChatSession::getUserId, userId)
                .orderByDesc(AIChatSession::getUpdatedAt)));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public Result<Boolean> deleteSession(@PathVariable String sessionId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.failed("未登录");
        }
        return Result.success(aiAssistantService.remove(new LambdaQueryWrapper<AIChatSession>()
                .eq(AIChatSession::getSessionId, sessionId)
                .eq(AIChatSession::getUserId, userId)));
    }
}
