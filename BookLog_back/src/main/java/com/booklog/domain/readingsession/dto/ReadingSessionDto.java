package com.booklog.domain.readingsession.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public class ReadingSessionDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "읽기 세션 저장 요청")
    public static class CreateRequest {

        @NotNull(message = "내 서재 ID는 필수입니다.")
        private Integer userBookId;

        @NotBlank(message = "ISBN은 필수입니다.")
        private String isbn;

        @Min(value = 0, message = "시작 페이지는 0 이상이어야 합니다.")
        private Integer startPage;

        @Min(value = 0, message = "종료 페이지는 0 이상이어야 합니다.")
        private Integer endPage;

        @Min(value = 0, message = "집중 시간은 0 이상이어야 합니다.")
        private Integer durationSec;

        private String mode; // timer / stopwatch / pageonly

        private LocalDate sessionDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "읽기 세션 응답")
    public static class Response {

        private Integer sessionId;
        private String isbn;
        private String bookTitle;
        private String coverUrl;
        private Integer startPage;
        private Integer endPage;
        private Integer pagesRead;
        private Integer durationSec;
        private String mode;
        private LocalDate sessionDate;
        private java.time.LocalDateTime createdAt;
    }
}
