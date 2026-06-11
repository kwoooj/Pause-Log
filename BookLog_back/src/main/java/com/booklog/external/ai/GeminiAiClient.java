package com.booklog.external.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class GeminiAiClient {

    private final RestTemplate restTemplate;

    @Value("${spring.ai.googleai.api-key:}")
    private String apiKey;

    @Value("${spring.ai.googleai.chat.options.model:gemini-2.0-flash}")
    private String model;

    public String analyzeSimilarity(String sourceLog, String targetLog) {
        String prompt = """
                두 독서 기록의 문맥과 감상 유사도를 분석해 주세요.
                반드시 JSON 하나만 반환하세요.
                형식: {"similarity_score": 0.0, "matched_reason": "유사하다고 판단한 이유"}

                [기록1]
                %s

                [기록2]
                %s
                """.formatted(sourceLog, targetLog);

        return callAiAndCleanJson(prompt, fallbackSimilarity(sourceLog, targetLog));
    }

    public String generateBookReport(String bookTitle, String logContents) {
        String prompt = """
                사용자가 '%s'를 읽으며 남긴 독서 기록을 분석해 주세요.
                반드시 JSON 하나만 반환하세요.
                형식: {"summary":"전체 독서 감상 요약", "keywords":["키워드"], "thought_change":"생각의 변화", "dominant_emotion":"대표 감정"}

                [독서 기록]
                %s
                """.formatted(bookTitle, logContents);

        return callAiAndCleanJson(prompt, """
                {"summary":"독서 기록을 바탕으로 사용자의 감상을 요약했습니다.","keywords":["독서","기록"],"thought_change":"기록을 통해 생각을 정리했습니다.","dominant_emotion":"성찰"}""");
    }

    public String generateBookIntroduction(String bookTitle, String logContents) {
        String prompt = """
                사용자가 '%s'를 읽으며 남긴 독서 기록을 바탕으로 사용자 관점의 책 소개를 작성해 주세요.
                반드시 JSON 하나만 반환하세요.
                형식: {"introduction":"책 소개 문장"}

                [독서 기록]
                %s
                """.formatted(bookTitle, logContents);

        return callAiAndCleanJson(prompt, """
                {"introduction":"사용자의 독서 기록을 바탕으로 다시 소개할 만한 책입니다."}""");
    }

    private String callAiAndCleanJson(String prompt, String fallbackJson) {
        if (apiKey == null || apiKey.isBlank()) {
            return fallbackJson;
        }

        try {
            URI uri = UriComponentsBuilder
                    .fromUriString("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent")
                    .queryParam("key", apiKey)
                    .buildAndExpand(model)
                    .toUri();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> request = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", prompt))
                    ))
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(uri, new HttpEntity<>(request, headers), Map.class);
            String text = extractText(response);
            return cleanJson(text != null ? text : fallbackJson);
        } catch (Exception e) {
            log.warn("AI API call failed. fallback response will be used: {}", e.getMessage());
            return fallbackJson;
        }
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> response) {
        if (response == null) {
            return null;
        }
        Object candidatesObject = response.get("candidates");
        if (!(candidatesObject instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidate)) {
            return null;
        }
        Object contentObject = candidate.get("content");
        if (!(contentObject instanceof Map<?, ?> content)) {
            return null;
        }
        Object partsObject = content.get("parts");
        if (!(partsObject instanceof List<?> parts) || parts.isEmpty()) {
            return null;
        }
        Object firstPart = parts.get(0);
        if (!(firstPart instanceof Map<?, ?> part)) {
            return null;
        }
        Object text = part.get("text");
        return text instanceof String value ? value : null;
    }

    private String cleanJson(String text) {
        String cleanText = text.replace("```json", "").replace("```", "").trim();
        int startIndex = cleanText.indexOf('{');
        int endIndex = cleanText.lastIndexOf('}');
        if (startIndex >= 0 && endIndex > startIndex) {
            return cleanText.substring(startIndex, endIndex + 1);
        }
        return cleanText;
    }

    private String fallbackSimilarity(String sourceLog, String targetLog) {
        double score = sourceLog != null && targetLog != null && sourceLog.equals(targetLog) ? 0.95 : 0.5;
        return """
                {"similarity_score": %.2f, "matched_reason": "외부 AI 응답을 사용할 수 없어 기본 유사도 결과를 반환했습니다."}""".formatted(score);
    }
}
