package com.booklog.domain.pauselog.dto;

import com.booklog.domain.pauselog.model.PauseLog;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PauseLogDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "퍼즈 로그 작성 요청")
    public static class CreateRequest {
        @NotBlank(message = "ISBN은 필수입니다.")
        private String isbn;

        @NotNull(message = "페이지 번호는 필수입니다.")
        @Min(value = 1, message = "페이지 번호는 1 이상이어야 합니다.")
        private Integer pageNum;

        @NotBlank(message = "인용구는 필수입니다.")
        private String quotedText;

        @NotBlank(message = "감상은 필수입니다.")
        private String comment;

        private LocalDate logDate;

        public PauseLog toEntity(String userId) {
            return PauseLog.builder()
                    .userId(userId)
                    .isbn(isbn)
                    .pageNum(pageNum)
                    .quotedText(quotedText)
                    .comment(comment)
                    .logDate(logDate)
                    .isDeleted(false)
                    .build();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "퍼즈 로그 수정 요청")
    public static class UpdateRequest {
    	// 업데이트 시 인용구와 코멘트 수정을 따로 수정할 수 있게
        private String quotedText;

        private String comment;
    	
    	/*
         * [오류 교정 6번 - 통합 수정 DTO 적용 예정 위치]
         * 역할: 향후 인용구·코멘트·페이지·독서 날짜를 한 번의 PUT 요청으로 전달한다.
         * null은 "수정하지 않음"을 의미하며, pageNum 변경은 매칭 재계산 조건에 포함한다.
         */
        @Min(value = 1, message = "페이지 번호는 1 이상이어야 합니다.")
        private Integer pageNum;
        
        private LocalDate logDate;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "퍼즈 로그 응답")
    public static class Response {
        private Integer logId;
        private String userId;
        private String nickname;
        private String isbn;
        private String bookTitle;
        private String author;
        private Integer pageNum;
        private String quotedText;
        private String comment;
        private Integer likes;
        private Integer commentsCount;
        private Boolean isLiked;
        private LocalDate logDate;
        private LocalDateTime createdAt;
    }

    /*
     * [오류 교정 7번 - 책 상세 나의 기록 페이지 응답]
     * 역할: 기존 로그 응답(Response)은 그대로 유지하고, 책 상세 화면에서만
     * 현재 페이지 목록과 전체 페이지 정보를 함께 받을 수 있도록 감싼다.
     */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "퍼즈 로그 페이지 응답")
    public static class PageResponse {
        private List<Response> items;
        private int page;
        private int size;
        private int totalCount;
        private int totalPages;
    }
}
