package com.booklog.external.springai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Spring AI ChatClient 기반 도서 AI 요약 소개글 + 키워드 생성 서비스
 * 리포트와 동일한 ChatClient(OpenAI/GMS) 빈을 사용합니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpringAiBookSummaryService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public record BookSummaryResult(String shortSummary, String keyword) {}

    /**
     * 알라딘 API에서 가져온 description 기반으로 AI 요약 소개글과 핵심 키워드를 생성합니다.
     * description이 없거나 AI 호출 실패 시 null을 반환해 저장을 막지 않습니다.
     */
    public BookSummaryResult generateSummaryAndKeyword(String title, String description) {
        if (description == null || description.isBlank()) {
            log.info("책 소개글 없음 — AI 생성 건너뜀 (title: {})", title);
            return new BookSummaryResult(null, null);
        }

        String prompt = """
                당신은 친절하고 트렌디한 도서 추천 전문가입니다.
                아래 제공된 책의 긴 소개글을 독자들이 한눈에 파악할 수 있도록 쉽고 매력적으로 요약해주세요.

                [도서 제목]
                %s

                [원문 소개글]
                %s

                다음 JSON 형식으로만 답변해주세요 (다른 설명이나 텍스트 없이 JSON만 반환):
                {
                  "shortSummary": "3~4문장으로 정돈된 친근한 어조의 핵심 요약 (~해요, ~종류의 책이에요 등)",
                  "keyword": "이 책을 정의하는 핵심 키워드 3가지 (쉼표로 구분)"
                }
                """.formatted(title, description);

        try {
            String raw = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            String json = cleanJson(raw);
            JsonNode node = objectMapper.readTree(json);

            String shortSummary = node.path("shortSummary").asText(null);
            String keyword = node.path("keyword").asText(null);

            log.info("책 AI 소개 생성 완료 (title: {})", title);
            return new BookSummaryResult(shortSummary, keyword);

        } catch (Exception e) {
            log.warn("책 AI 소개 생성 실패 (title: {}): {}", title, e.getMessage());
            return new BookSummaryResult(null, null);
        }
    }

    private String cleanJson(String text) {
        String s = text.replace("```json", "").replace("```", "").trim();
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        return (start >= 0 && end > start) ? s.substring(start, end + 1) : s;
    }
}
