package com.booklog.domain.library.dto;

import com.booklog.domain.library.model.ReadingStatus;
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
        @NotNull(message = "현재 페이지는 필수입니다.")
        @Min(value = 0, message = "페이지는 0 이상이어야 합니다.")
        private Integer currentPage;
        private ReadingStatus status;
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
        private Integer progressRate;
        private LocalDate readStartDate;
        private LocalDate readCompleteDate;
    }
}
