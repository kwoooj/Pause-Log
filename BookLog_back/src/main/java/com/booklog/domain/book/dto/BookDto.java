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

        public static Response fromEntity(Book book) {
            return Response.builder()
                    .isbn(book.getIsbn())
                    .title(book.getTitle())
                    .author(book.getAuthor())
                    .publisher(book.getPublisher())
                    .coverUrl(book.getCoverUrl())
                    .description(book.getDescription())
                    .totalPages(book.getTotalPages())
                    .build();
        }
    }
}
