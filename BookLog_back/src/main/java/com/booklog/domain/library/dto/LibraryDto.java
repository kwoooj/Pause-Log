package com.booklog.domain.library.dto;

import com.booklog.domain.library.model.ReadingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class LibraryDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "내 서재 도서 추가 요청")
    public static class AddRequest {
        @NotBlank(message = "ISBN은 필수입니다.")
        private String isbn;
        private ReadingStatus status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "독서 진척도/상태 업데이트 요청")
    public static class UpdateProgressRequest {

        @Min(value = 0, message = "페이지는 0 이상이어야 합니다.")
        private Integer currentPage;
        private ReadingStatus status;
        
        // 추가 사항
        @Min(value = 1, message = "페이지는 1 이상이어야 함.")
        private Integer customTotalPages;

        /*
         * [내서재 고도화 6단계 - 완성 코드: 별점 수정 요청]
         * 역할: 사용자별 별점을 0.5점 단위의 1~10 정수 스케일로 전달받는다.
         */
        @Min(value = 1, message = "별점은 0.5점 이상이어야 합니다.")
        @Max(value = 10, message = "별점은 5.0점 이하여야 합니다.")
        private Integer rating;

        /*
         * [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 수정 요청]
         * 역할: 공용 도서 제목이 아니라 내 서재 기준 표시 제목만 수정한다.
         */
        private String customTitle;
         
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "내 서재 도서 응답")
    public static class Response {
        private Integer userBookId;
        private String isbn;
        private String title;
        private String author;
        private String coverUrl;
        private ReadingStatus status;
        private Integer currentPage;
        private Integer totalPages;
        
        // 추가 사항
        private Integer customTotalPages;
        private Integer effectiveTotalPages;
        /*
         * [내서재 고도화 6단계 - 완성 코드: 별점 응답]
         * 역할: 사용자별 별점을 1~10 정수 스케일로 프런트에 전달한다.
         */
        private Integer rating;
        /*
         * [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 응답]
         * 역할: 프런트에서 customTitle이 있으면 공용 title보다 우선 표시할 수 있게 전달한다.
         */
        private String customTitle;
        ///////////
        /*
         * 역할: 내 서재 카드에서 현재 사용자가 해당 도서에 작성한 삭제되지 않은 로그 수를 표시한다.
         * UserBookMapper에서 user_id와 isbn 기준으로 pause_logs를 집계해 채운다.
         */
        private Integer myLogCount;
        
        private Integer progressRate;
        private LocalDate readStartDate;
        private LocalDate readCompleteDate;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "책 상태 히스토리 응답")
    public static class StatusHistoryResponse {
        private Integer userBookId;
        private String isbn;
        private String title;
        private ReadingStatus status;
        private LocalDateTime changedAt;
    }
}
