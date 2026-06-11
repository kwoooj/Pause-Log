package com.booklog.domain.library.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.library.dto.LibraryDto;
import com.booklog.domain.library.model.ReadingStatus;
import com.booklog.domain.library.service.LibraryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Library API", description = "내 서재 도서 관리 (상태 관리, 진척도 추적) API")
@RestController
@RequestMapping("/api/v1/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;

    /**
     * [POST] 내 서재에 도서 추가
     * URI: /api/v1/library
     */
    @Operation(summary = "내 서재 도서 등록", description = "검색된 책을 '읽고 싶은' 혹은 '읽는 중'인 책으로 내 서재에 담습니다.")
    @PostMapping
    public ResponseEntity<Integer> addBook(
            @AuthenticationPrincipal String userId,
            @RequestBody LibraryDto.AddRequest request) {
        Integer userBookId = libraryService.addBookToLibrary(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(userBookId);
    }

    /**
     * [GET] 내 서재 목록 조회 (상태 필터링 지원)
     * URI: /api/v1/library?status=READING
     */
    @Operation(summary = "내 서재 목록 조회", description = "상태별(WISH, READING, COMPLETED) 또는 전체 서재 도서 목록을 진척률과 함께 조회합니다.")
    @GetMapping
    public ResponseEntity<List<LibraryDto.Response>> getLibrary(
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "status", required = false) ReadingStatus status,
            @RequestParam(name = "sort", required = false, defaultValue = "recent") String sort) {
        List<LibraryDto.Response> myLibrary = libraryService.getMyLibrary(userId, status, sort);
        return ResponseEntity.ok(myLibrary);
    }

    /**
     * [PUT] 내 서재 도서 진척도/상태 수정
     * URI: /api/v1/library/{userBookId}
     */
    @Operation(summary = "독서 진행 상황 업데이트", description = "현재 읽은 페이지 번호와 상태를 변경합니다. 끝페이지 도달 시 자동 완독 처리됩니다.")
    @PutMapping("/{userBookId}")
    public ResponseEntity<String> updateProgress(
            @AuthenticationPrincipal String userId,
            @PathVariable("userBookId") Integer userBookId,
            @Valid @RequestBody LibraryDto.UpdateProgressRequest request) {
        libraryService.updateReadingProgress(userId, userBookId, request);
        return ResponseEntity.ok("독서 진행 상황이 성공적으로 반영되었습니다.");
    }

    /**
     * [DELETE] 내 서재에서 도서 삭제
     * URI: /api/v1/library/{userBookId}
     */
    @Operation(summary = "내 서재 도서 삭제", description = "내 서재에 담긴 책을 영구적으로 방출(삭제)합니다.")
    @DeleteMapping("/{userBookId}")
    public ResponseEntity<String> removeBook(
            @AuthenticationPrincipal String userId,
            @PathVariable("userBookId") Integer userBookId) {
        libraryService.removeBookFromLibrary(userId, userBookId);
        return ResponseEntity.ok("서재에서 도서가 정상적으로 삭제되었습니다.");
    }
}