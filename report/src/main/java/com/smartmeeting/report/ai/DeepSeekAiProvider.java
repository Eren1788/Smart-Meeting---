package com.smartmeeting.report.ai;

import com.smartmeeting.common.constant.SystemConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * DeepSeek AI 提供者
 * 调用DeepSeek API生成会议摘要
 */
@Service
public class DeepSeekAiProvider implements AiProvider {

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.api-url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String generateExtract(String rawContent) {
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

            if (response.getBody() != null && response.getBody().containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            return "AI摘要生成失败，请稍后重试";
        } catch (Exception e) {
            return "AI服务暂时不可用: " + e.getMessage();
        }
    }
}
