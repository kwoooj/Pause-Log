package com.booklog.domain.community.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

public class AiMatchDto {

    /**
     * [이벤트 객체] 퍼즈 로그 작성 시 발행되는 데이터 캡슐
     */
    @Getter
    @AllArgsConstructor
    public static class PauseLogCreatedEvent {
        private final Integer newLogId;
        private final String userId;
        private final String isbn;
        private final String fullContent; // 인용구 + 감상 (AI 프롬프트용)
    }

    /**
     * [파싱 DTO] AI의 JSON 응답을 매핑할 객체
     */
    @Getter
    @NoArgsConstructor
    public static class AiResponse {
        @JsonProperty("similarity_score")
        private Double similarityScore;

        @JsonProperty("matched_reason")
        private String matchedReason;
    }
}