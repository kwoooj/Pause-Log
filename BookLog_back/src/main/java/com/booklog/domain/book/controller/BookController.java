package com.booklog.domain.book.controller;

import com.booklog.domain.book.dto.BookDto;
import com.booklog.domain.book.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Book API", description = "알라딘 API 연동 및 도서 검색/조회/등록 API")
@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    /**
     * [GET] 도서 검색 (알라딘 API 연동, 페이지네이션)
     * API: /api/v1/books/search?keyword=소년이온다&page=1
     * Auth: ❌ (토큰 불필요)
     */
    @Operation(summary = "도서 검색 (외부 연동)", description = "알라딘 API를 통해 키워드로 도서를 검색합니다. page는 1부터 시작합니다.")
    @GetMapping("/search")
    public ResponseEntity<BookDto.SearchResult> searchBooks(
            @RequestParam(name = "keyword") String keyword,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "queryType", defaultValue = "Keyword") String queryType) {
        int start = (Math.max(page, 1) - 1) * 10 + 1;
        return ResponseEntity.ok(bookService.searchBooks(keyword, start, queryType));
    }
    
    /**
     * [GET] 로컬 DB 도서 검색 (제목/저자 기반)
     */
    @Operation(summary = "DB 내부 도서 검색", description = "DB에 이미 저장된 도서 중 제목이나 저자로 검색합니다.")
    @GetMapping("/local-search")
    public ResponseEntity<List<BookDto.Response>> searchLocalBooks(@RequestParam("keyword") String keyword) {
        return ResponseEntity.ok(bookService.searchLocalBooks(keyword));
    }

    /*
     * 역할: 인증 없이 GET /api/v1/books/popular로 최근 7일 인기 도서 Top 5를 반환한다.
     */
    @Operation(
            summary = "주간 인기 도서 Top 5",
            description = "오늘을 포함한 최근 7일 동안 작성된 로그 수를 ISBN별로 집계하여 상위 5권을 반환합니다.")
    @GetMapping("/popular")
    public ResponseEntity<List<BookDto.PopularResponse>> getPopularBooks() {
        return ResponseEntity.ok(bookService.getPopularBooks());
    }

    /**
     * [GET] 도서 상세 정보 조회 (스마트 폴백)
     * API: /api/v1/books/{isbn}
     * Auth: ⭕️ (토큰 필요)
     */
    @Operation(summary = "도서 상세 정보 조회", description = "DB를 우선 조회하고, 없으면 API에서 가져와 자동 저장 후 반환합니다.")
    @GetMapping("/{isbn}")
    public ResponseEntity<BookDto.Response> getBookDetail(@PathVariable("isbn") String isbn) {
        BookDto.Response response = bookService.getBookDetail(isbn);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "AI 도서 소개/키워드 생성", description = "도서 기본 정보는 즉시 보여주고, AI 소개와 키워드는 별도 요청으로 생성합니다.")
    @PostMapping("/{isbn}/summary")
    public ResponseEntity<BookDto.Response> generateBookSummary(@PathVariable("isbn") String isbn) {
        BookDto.Response response = bookService.generateBookSummary(isbn);
        return ResponseEntity.ok(response);
    }

    /**
     * [POST] 도서 DB 강제 등록
     * API: /api/v1/books
     * Auth: ⭕️ (토큰 필요)
     */
    @Operation(summary = "도서 DB 등록", description = "검색된 도서 정보를 우리 서비스 DB에 영구 등록합니다.")
    @PostMapping
    public ResponseEntity<BookDto.Response> registerBook(@RequestBody BookDto.RegisterRequest request) {
        BookDto.Response response = bookService.registerBook(request);
        // 생성 완료됨을 명시하는 201 Created 반환
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
}
