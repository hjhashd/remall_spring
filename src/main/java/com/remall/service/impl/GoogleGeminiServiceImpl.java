package com.remall.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.remall.dto.AIChatMessageDto;
import com.remall.service.GoogleGeminiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class GoogleGeminiServiceImpl implements GoogleGeminiService {

    @Value("${ai.gemini.api-key:}")
    private String apiKey;

    @Value("${ai.gemini.model:gemini-2.5-flash}")
    private String modelName;

    private static final String GEMINI_API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    @Override
    public String generateReviewSummary(String productName, String reviewsJson) {
        if (StrUtil.isBlank(apiKey)) {
            log.warn("Gemini API key is not configured, returning mock summary.");
            return mockSummary();
        }

        String prompt = String.format(
                "请分析以下商品评价，生成结构化摘要。\n\n商品名称：%s\n评价列表：\n%s\n\n请分析并返回以下内容（必须只返回原生JSON格式，不要包含任何markdown修饰符）：\n" +
                        "{\n" +
                        "  \"overallRating\": 4.5,\n" +
                        "  \"summary\": \"一句话总结\",\n" +
                        "  \"pros\": [\"优点1\", \"优点2\"],\n" +
                        "  \"cons\": [\"缺点1\", \"缺点2\"],\n" +
                        "  \"purchaseAdvice\": \"购买建议\",\n" +
                        "  \"tags\": [\"标签1\", \"标签2\"]\n" +
                        "}\n" +
                        "注意：\n1. 必须基于真实评价内容分析，不要编造\n2. 优缺点各提取 2-5 条最主要的\n3. 标签提取 4-8 个高频词\n4. 购买建议要客观，指出适合什么类型的买家\n",
                productName, reviewsJson);

        return callGeminiPlain(prompt);
    }

    @Override
    public String generateChatResponse(List<AIChatMessageDto> messages, String systemPrompt) {
        if (StrUtil.isBlank(apiKey)) {
            log.warn("Gemini API key is not configured, returning mock chat.");
            return "{\"recommendedIds\":[], \"reasons\":{}, \"advice\":\"The AI service is unavailable due to missing API Key.\"}";
        }

        JSONObject requestBody = new JSONObject();

        JSONArray contents = new JSONArray();
        for (AIChatMessageDto msg : messages) {
            JSONObject content = new JSONObject();
            content.set("role", msg.getRole());
            JSONArray parts = new JSONArray();
            JSONObject part = new JSONObject();
            part.set("text", msg.getText());
            parts.add(part);
            content.set("parts", parts);
            contents.add(content);
        }
        requestBody.set("contents", contents);

        if (StrUtil.isNotBlank(systemPrompt)) {
            JSONObject sysInstObj = new JSONObject();
            JSONArray sysParts = new JSONArray();
            JSONObject sysPart = new JSONObject();
            sysPart.set("text", systemPrompt);
            sysParts.add(sysPart);
            sysInstObj.set("parts", sysParts);
            requestBody.set("systemInstruction", sysInstObj);
        }

        return callGeminiApi(requestBody);
    }

    private String callGeminiPlain(String prompt) {
        JSONObject requestBody = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        content.set("role", "user");
        JSONArray parts = new JSONArray();
        JSONObject part = new JSONObject();
        part.set("text", prompt);
        parts.add(part);
        content.set("parts", parts);
        contents.add(content);
        requestBody.set("contents", contents);

        return callGeminiApi(requestBody);
    }

    private String callGeminiApi(JSONObject requestBody) {
        String url = GEMINI_API_BASE_URL + modelName + ":generateContent?key=" + apiKey;
        try (HttpResponse response = HttpRequest.post(url)
                .header("Content-Type", "application/json")
                .body(requestBody.toString())
                .execute()) {

            if (response.isOk()) {
                String body = response.body();
                JSONObject jsonResponse = JSONUtil.parseObj(body);
                JSONArray candidates = jsonResponse.getJSONArray("candidates");
                if (candidates != null && !candidates.isEmpty()) {
                    JSONObject firstCandidate = candidates.getJSONObject(0);
                    JSONObject content = firstCandidate.getJSONObject("content");
                    JSONArray responseParts = content.getJSONArray("parts");
                    if (responseParts != null && !responseParts.isEmpty()) {
                        String text = responseParts.getJSONObject(0).getStr("text");
                        if (text != null && text.startsWith("```json")) {
                            text = text.substring(7);
                            if (text.endsWith("```")) {
                                text = text.substring(0, text.length() - 3);
                            }
                        } else if (text != null && text.startsWith("```")) {
                            text = text.substring(3);
                            if (text.endsWith("```")) {
                                text = text.substring(0, text.length() - 3);
                            }
                        }
                        return text != null ? text.trim() : "";
                    }
                }
            } else {
                log.error("Gemini API call failed. Status: {}, Body: {}", response.getStatus(), response.body());
            }
        } catch (Exception e) {
            log.error("Error communicating with Gemini API", e);
        }
        return null;
    }

    private String mockSummary() {
        return "{\n" +
                "  \"overallRating\": 4.5,\n" +
                "  \"summary\": \"[Mock] 这是一个模拟摘要，由于缺少API Key。\",\n" +
                "  \"pros\": [\"质量不错\", \"发货快\"],\n" +
                "  \"cons\": [\"包装简陋\"],\n" +
                "  \"purchaseAdvice\": \"建议购买\",\n" +
                "  \"tags\": [\"好评\", \"实惠\"]\n" +
                "}";
    }

    @Override
    public void streamChatResponse(List<AIChatMessageDto> messages, String systemPrompt,
            java.util.function.Consumer<String> onChunk,
            Runnable onComplete,
            java.util.function.Consumer<Throwable> onError) {
        if (StrUtil.isBlank(apiKey)) {
            onChunk.accept(
                    "【模拟回答】由于未配置大模型 API Key，现通过本地模拟数据返回，商品推荐如下。\n```json\n{\"recommendedIds\":[],\"reasons\":{}}\n```");
            onComplete.run();
            return;
        }

        JSONObject requestBody = new JSONObject();
        JSONArray contents = new JSONArray();
        for (AIChatMessageDto msg : messages) {
            JSONObject content = new JSONObject();
            content.set("role", msg.getRole());
            JSONArray parts = new JSONArray();
            JSONObject part = new JSONObject();
            part.set("text", msg.getText());
            parts.add(part);
            content.set("parts", parts);
            contents.add(content);
        }
        requestBody.set("contents", contents);

        if (StrUtil.isNotBlank(systemPrompt)) {
            JSONObject sysInstObj = new JSONObject();
            JSONArray sysParts = new JSONArray();
            JSONObject sysPart = new JSONObject();
            sysPart.set("text", systemPrompt);
            sysParts.add(sysPart);
            sysInstObj.set("parts", sysParts);
            requestBody.set("systemInstruction", sysInstObj);
        }

        String url = GEMINI_API_BASE_URL + modelName + ":streamGenerateContent?alt=sse&key=" + apiKey;

        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(url))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .build();

        client.sendAsync(request, java.net.http.HttpResponse.BodyHandlers.ofLines())
                .thenAccept(response -> {
                    response.body().forEach(line -> {
                        if (line.startsWith("data:")) {
                            try {
                                String jsonStr = line.substring(5).trim();
                                JSONObject jsonResponse = JSONUtil.parseObj(jsonStr);
                                JSONArray candidates = jsonResponse.getJSONArray("candidates");
                                if (candidates != null && !candidates.isEmpty()) {
                                    JSONObject firstCandidate = candidates.getJSONObject(0);
                                    JSONObject content = firstCandidate.getJSONObject("content");
                                    JSONArray responseParts = content.getJSONArray("parts");
                                    if (responseParts != null && !responseParts.isEmpty()) {
                                        String text = responseParts.getJSONObject(0).getStr("text");
                                        if (text != null) {
                                            onChunk.accept(text);
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                // Ignore parse errors for partial chunks or non-json lines
                            }
                        }
                    });
                    onComplete.run();
                })
                .exceptionally(e -> {
                    log.error("Streaming API error", e);
                    onError.accept(e);
                    return null;
                });
    }
}
