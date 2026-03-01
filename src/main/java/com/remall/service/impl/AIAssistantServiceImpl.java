package com.remall.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.dto.AIChatMessageDto;
import com.remall.dto.AIChatRequest;
import com.remall.dto.AIChatResponse;
import com.remall.entity.AIChatSession;
import com.remall.entity.Product;
import com.remall.mapper.AIChatSessionMapper;
import com.remall.mapper.ProductMapper;
import com.remall.service.AIAssistantService;
import com.remall.service.GoogleGeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIAssistantServiceImpl extends ServiceImpl<AIChatSessionMapper, AIChatSession>
        implements AIAssistantService {

    private final GoogleGeminiService googleGeminiService;
    private final ProductMapper productMapper;

    private static final String SYSTEM_PROMPT = "你是一位专业的二手交易平台(ReMall)导购助手。你的任务是帮助用户找到合适的商品，并提供专业的购物建议。\n" +
            "当需要返回推荐商品时，请务必在你的回复文本中附带一个特殊的JSON格式数据，格式如下：\n" +
            "```json\n" +
            "{\n" +
            "  \"recommendedIds\": [1, 2],\n" +
            "  \"reasons\": {\"1\": \"理由1\", \"2\": \"理由2\"}\n" +
            "}\n" +
            "```\n" +
            "推荐商品的列表：";

    @Override
    public AIChatResponse chat(Long userId, AIChatRequest request) {
        String sessionId = request.getSessionId();
        AIChatSession session;
        List<AIChatMessageDto> messages = new ArrayList<>();

        if (StrUtil.isBlank(sessionId)) {
            session = new AIChatSession();
            sessionId = IdUtil.fastSimpleUUID();
            session.setSessionId(sessionId);
            session.setUserId(userId);
            session.setTitle(generateSessionTitle(request.getMessage()));
            session.setMessages(new ArrayList<>());
            save(session);
        } else {
            session = getById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                throw new RuntimeException("会话不存在");
            }
            if (session.getMessages() != null) {
                messages.addAll(session.getMessages());
            }
        }

        AIChatMessageDto userMsg = new AIChatMessageDto();
        userMsg.setRole("user");
        userMsg.setText(request.getMessage());
        messages.add(userMsg);

        List<AIChatMessageDto> contextMessages = messages.size() > 10
                ? messages.subList(messages.size() - 10, messages.size())
                : messages;

        List<Product> topProducts = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreatedAt)
                .last("LIMIT 20"));

        StringBuilder productContext = new StringBuilder();
        for (Product p : topProducts) {
            productContext.append(String.format("ID:%d, 名称:%s, 价格:%s\n",
                    p.getProductId(), p.getName(), p.getPrice() != null ? p.getPrice().toString() : "0.00"));
        }

        String actualSystemPrompt = SYSTEM_PROMPT + "\n以下是平台部分可选商品列表：\n" + productContext.toString();

        String apiResponse = googleGeminiService.generateChatResponse(contextMessages, actualSystemPrompt);

        AIChatResponse response = new AIChatResponse();
        response.setSessionId(sessionId);

        if (StrUtil.isNotBlank(apiResponse)) {
            String pureText = apiResponse;
            int jsonStart = apiResponse.indexOf("```json");
            if (jsonStart != -1) {
                int jsonEnd = apiResponse.indexOf("```", jsonStart + 7);
                if (jsonEnd != -1) {
                    pureText = apiResponse.substring(0, jsonStart) + apiResponse.substring(jsonEnd + 3);
                    String jsonStr = apiResponse.substring(jsonStart + 7, jsonEnd).trim();
                    try {
                        JSONObject jsonObj = JSONUtil.parseObj(jsonStr);
                        JSONArray recIds = jsonObj.getJSONArray("recommendedIds");
                        JSONObject reasons = jsonObj.getJSONObject("reasons");
                        if (recIds != null && !recIds.isEmpty()) {
                            List<Integer> ids = recIds.toList(Integer.class);
                            List<Product> recProducts = productMapper.selectBatchIds(ids);
                            List<AIChatResponse.ProductRecommendation> recmList = new ArrayList<>();
                            for (Product p : recProducts) {
                                AIChatResponse.ProductRecommendation rec = new AIChatResponse.ProductRecommendation();
                                rec.setProductId(p.getProductId());
                                rec.setName(p.getName());
                                rec.setPrice(p.getPrice() != null ? p.getPrice().doubleValue() : 0.0);
                                rec.setReason(reasons != null ? reasons.getStr(p.getProductId().toString()) : "系统推荐");
                                recmList.add(rec);
                            }
                            response.setRecommendations(recmList);
                        }
                    } catch (Exception e) {
                        log.error("Failed to parse recommended JSON.", e);
                    }
                }
            }

            response.setReply(pureText.trim());

            AIChatMessageDto modelMsg = new AIChatMessageDto();
            modelMsg.setRole("model");
            modelMsg.setText(pureText.trim());
            if (response.getRecommendations() != null && !response.getRecommendations().isEmpty()) {
                modelMsg.setRecommendations(response.getRecommendations());
            }
            messages.add(modelMsg);

            session.setMessages(messages);
            updateById(session);

        } else {
            response.setReply("抱歉，API调用失败，我暂时无法回答您的问题。");
        }

        return response;
    }

    @Override
    public String generateSessionTitle(String firstMessage) {
        if (StrUtil.isBlank(firstMessage)) {
            return "新会话";
        }
        return firstMessage.length() > 20 ? firstMessage.substring(0, 20) + "..." : firstMessage;
    }

    @Override
    public void streamChat(Long userId, String sessionId, String message,
            java.util.function.Consumer<String> onChunk,
            java.util.function.Consumer<AIChatResponse> onComplete,
            java.util.function.Consumer<Throwable> onError) {
        AIChatSession session;
        List<AIChatMessageDto> messages = new ArrayList<>();

        if (StrUtil.isBlank(sessionId)) {
            session = new AIChatSession();
            sessionId = IdUtil.fastSimpleUUID();
            session.setSessionId(sessionId);
            session.setUserId(userId);
            session.setTitle(generateSessionTitle(message));
            session.setMessages(new ArrayList<>());
            save(session);
        } else {
            session = getById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                onError.accept(new RuntimeException("会话不存在"));
                return;
            }
            if (session.getMessages() != null) {
                messages.addAll(session.getMessages());
            }
        }

        final String finalSessionId = sessionId;

        AIChatMessageDto userMsg = new AIChatMessageDto();
        userMsg.setRole("user");
        userMsg.setText(message);
        messages.add(userMsg);

        List<AIChatMessageDto> contextMessages = messages.size() > 10
                ? messages.subList(messages.size() - 10, messages.size())
                : messages;

        List<Product> topProducts = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreatedAt)
                .last("LIMIT 20"));

        StringBuilder productContext = new StringBuilder();
        for (Product p : topProducts) {
            productContext.append(String.format("ID:%d, 名称:%s, 价格:%s\n",
                    p.getProductId(), p.getName(), p.getPrice() != null ? p.getPrice().toString() : "0.00"));
        }

        String actualSystemPrompt = SYSTEM_PROMPT + "\n以下是平台部分可选商品列表：\n" + productContext.toString();

        StringBuilder fullReply = new StringBuilder();

        googleGeminiService.streamChatResponse(contextMessages, actualSystemPrompt,
                chunk -> {
                    fullReply.append(chunk);
                    onChunk.accept(chunk);
                },
                () -> {
                    String apiResponse = fullReply.toString();
                    AIChatResponse response = new AIChatResponse();
                    response.setSessionId(finalSessionId);

                    if (StrUtil.isBlank(apiResponse)) {
                        response.setReply("抱歉，API调用失败，我暂时无法回答您的问题。");
                        onComplete.accept(response);
                        return;
                    }

                    String pureText = apiResponse;
                    int jsonStart = apiResponse.indexOf("```json");
                    if (jsonStart != -1) {
                        int jsonEnd = apiResponse.indexOf("```", jsonStart + 7);
                        if (jsonEnd != -1) {
                            pureText = apiResponse.substring(0, jsonStart) + apiResponse.substring(jsonEnd + 3);
                            String jsonStr = apiResponse.substring(jsonStart + 7, jsonEnd).trim();
                            try {
                                JSONObject jsonObj = JSONUtil.parseObj(jsonStr);
                                JSONArray recIds = jsonObj.getJSONArray("recommendedIds");
                                JSONObject reasons = jsonObj.getJSONObject("reasons");
                                if (recIds != null && !recIds.isEmpty()) {
                                    List<Integer> ids = recIds.toList(Integer.class);
                                    List<Product> recProducts = productMapper.selectBatchIds(ids);
                                    List<AIChatResponse.ProductRecommendation> recmList = new ArrayList<>();
                                    for (Product p : recProducts) {
                                        AIChatResponse.ProductRecommendation rec = new AIChatResponse.ProductRecommendation();
                                        rec.setProductId(p.getProductId());
                                        rec.setName(p.getName());
                                        rec.setPrice(p.getPrice() != null ? p.getPrice().doubleValue() : 0.0);
                                        rec.setReason(
                                                reasons != null ? reasons.getStr(p.getProductId().toString()) : "系统推荐");
                                        recmList.add(rec);
                                    }
                                    response.setRecommendations(recmList);
                                }
                            } catch (Exception e) {
                                log.error("Failed to parse recommended JSON.", e);
                            }
                        }
                    }

                    response.setReply(pureText.trim());

                    AIChatMessageDto modelMsg = new AIChatMessageDto();
                    modelMsg.setRole("model");
                    modelMsg.setText(pureText.trim());
                    if (response.getRecommendations() != null && !response.getRecommendations().isEmpty()) {
                        modelMsg.setRecommendations(response.getRecommendations());
                    }
                    messages.add(modelMsg);

                    session.setMessages(messages);
                    updateById(session);

                    onComplete.accept(response);
                },
                onError);
    }
}
