package com.booklog.domain.book.dto;

import com.booklog.domain.book.model.Book;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

public class BookDto {

    @Getter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(description = "도서 검색 결과 (페이징 포함)")
    public static class SearchResult {
        private int totalCount;
        private List<Response> items;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "도서 등록 요청")
    public static class RegisterRequest {
        private String isbn;
        private String title;
        private String author;
        private String publisher;
        private String coverUrl;
        private String description;
        private int totalPages;
        private boolean isDeleted;
        private String shortSummary;
        private String keyword;

        public Book toEntity() {
            return Book.builder()
                    .isbn(isbn)
                    .title(title)
                    .author(author)
                    .publisher(publisher)
                    .coverUrl(coverUrl)
                    .description(description)
                    .totalPages(totalPages)
                    .isDeleted(isDeleted)
                    .shortSummary(shortSummary)
                    .keyword(keyword)
                    .build();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "도서 수정 요청")
    public static class UpdateRequest {
        private String title;
        private String author;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "도서 응답")
    public static class Response {
        private String isbn;
        private String title;
        private String author;
        private String publisher;
        private String coverUrl;
        private String description;
        private int totalPages;
        private String shortSummary;
        private String keyword;

        public static Response fromEntity(Book book) {
            return Response.builder()
                    .isbn(book.getIsbn())
                    .title(book.getTitle())
                    .author(book.getAuthor())
                    .publisher(book.getPublisher())
                    .coverUrl(book.getCoverUrl())
                    .description(book.getDescription())
                    .totalPages(book.getTotalPages())
                    .shortSummary(book.getShortSummary())
                    .keyword(book.getKeyword())
                    .build();
        }
    }

    /*
     * 역할: 최근 7일 로그 수를 기준으로 집계한 인기 도서 정보를 일반 도서 응답과 분리해 전달한다.
     * logCount는 SQL COUNT 결과를 안전하게 수용하도록 Long 타입을 사용한다.
     */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "주간 인기 도서 응답")
    public static class PopularResponse {
        @Schema(description = "도서 ISBN")
        private String isbn;
    
        @Schema(description = "도서 제목")
        private String title;
    
        @Schema(description = "저자")
        private String author;
    
        @Schema(description = "도서 표지 이미지 URL")
        private String coverUrl;
    
        @Schema(description = "최근 7일 동안 작성된 로그 수")
        private Long logCount;
    }
}
