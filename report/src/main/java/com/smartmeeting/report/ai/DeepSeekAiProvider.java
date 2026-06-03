package com.smartmeeting.report.ai;

import com.smartmeeting.common.constant.SystemConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * DeepSeek AI 提供者
 * 调用DeepSeek API生成会议摘要
 */
@Service
public class DeepSeekAiProvider implements AiProvider {

    @Value("${deepseek.api-key:}")
    private String apiKey;

    @Value("${deepseek.api-url:https://api.deepseek.com/v1/chat/completions}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String generateExtract(String rawContent) {
        // 校验 API Key 是否已配置
        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException("请先配置有效的 DeepSeek API Key");
        }

        // Token成本控制 - 超过5000字符截断
        if (rawContent.length() > SystemConstants.AI_MAX_CHARS) {
            rawContent = rawContent.substring(0, SystemConstants.AI_MAX_CHARS);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> requestBody = Map.of(
                    "model", "deepseek-chat",
                    "messages", List.of(
                            Map.of("role", "system", "content", SystemConstants.AI_SYSTEM_PROMPT),
                            Map.of("role", "user", "content", "请为以下会议记录生成摘要：\n\n" + rawContent)
                    ),
                    "temperature", 0.7,
                    "max_tokens", 2000
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl, request, Map.class);

            // 检查 API 返回的错误（如 key 无效、配额超限等）
            if (response.getBody() != null && response.getBody().containsKey("error")) {
                Map<String, Object> err = (Map<String, Object>) response.getBody().get("error");
                String errMsg = err != null ? (String) err.get("message") : "未知错误";
                throw new RuntimeException("AI服务调用失败: " + (errMsg != null ? errMsg : "请检查 API Key 是否正确"));
            }

            if (response.getBody() != null && response.getBody().containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            throw new RuntimeException("AI返回结果为空，请稍后重试");
        } catch (HttpClientErrorException e) {
            // HTTP 错误（如 401 未授权、429 限流等）
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED || e.getStatusCode() == HttpStatus.FORBIDDEN) {
                throw new RuntimeException("API Key 无效或已过期，请检查后重试");
            } else if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                throw new RuntimeException("API 请求过于频繁，请稍后重试");
            } else {
                throw new RuntimeException("AI服务调用失败（HTTP " + e.getStatusCode() + "），请稍后重试");
            }
        } catch (RuntimeException e) {
            // 我们自己抛出的异常（空key、API返回错误等）直接往外传
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("AI服务暂时不可用: " + e.getMessage());
        }
    }
}
