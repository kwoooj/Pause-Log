package com.booklog.domain.pauselog.controller;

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

import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.pauselog.service.PauseLogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@Tag(name = "PauseLog API", description = "독서 중 멈춤(Pause) 기록 작성 및 조회 API")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PauseLogController {

    private final PauseLogService pauseLogService;

    /**
     * [POST] 퍼즈 로그 작성
     */
    @Operation(summary = "로그 작성", description = "도서의 특정 페이지에 대한 감상(로그)을 작성합니다.")
    @PostMapping("/logs")
    public ResponseEntity<Integer> createLog(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody PauseLogDto.CreateRequest request) {
        Integer logId = pauseLogService.createLog(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(logId);
    }

    /**
     * [GET] 특정 책의 로그 목록
     */
    @Operation(summary = "책별 로그 조회", description = "특정 도서에 달린 로그를 페이징하여 조회합니다.")
    @GetMapping("/books/{isbn}/logs")
    public ResponseEntity<List<PauseLogDto.Response>> getLogsByBook(
            @PathVariable("isbn") String isbn,
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size) {
        List<PauseLogDto.Response> responses = pauseLogService.getLogsOfBook(isbn, userId, page, size);
        return ResponseEntity.ok(responses);
    }

    /**
     * [GET] 나의 로그 목록 조회
     */
    @Operation(summary = "나의 로그 조회", description = "내가 작성한 로그 목록을 페이징하여 조회합니다.")
    @GetMapping("/users/me/logs")
    public ResponseEntity<List<PauseLogDto.Response>> getMyLogs(
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size) {
        List<PauseLogDto.Response> responses = pauseLogService.getMyLogs(userId, page, size);
        return ResponseEntity.ok(responses);
    }

    /**
     * [GET] 책 상세 화면의 나의 기록 목록 조회
     */
    @Operation(summary = "내 책별 로그 조회", description = "내가 특정 도서에 작성한 로그를 페이지 단위로 조회합니다.")
    @GetMapping("/users/me/books/{isbn}/logs")
    /*
     * [오류 교정 7번 - 책 상세 나의 기록 전용 API]
     * 역할: 사용자 ID를 요청값으로 받지 않고 인증 정보의 userId만 사용해
     * 다른 사용자의 기록이 책 상세 화면에 섞이는 문제를 막는다.
     */
    public ResponseEntity<PauseLogDto.PageResponse> getMyLogsByBook(
            @AuthenticationPrincipal String userId,
            @PathVariable("isbn") String isbn,
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size,
            /*
             * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 파라미터]
             * 역할: 책 상세의 나의 기록 탭에서 선택한 정렬 기준을 서비스로 전달한다.
             */
            @RequestParam(name = "sort", defaultValue = "date_desc") String sort) {

        return ResponseEntity.ok(
                pauseLogService.getMyLogsOfBook(userId, isbn, page, size, sort)
        );
    }

    /**
     * [GET] 로그 단건 상세 조회
     */
    @Operation(summary = "단건 로그 상세 조회", description = "로그 1개의 상세 정보(댓글, 공감 기능과 연계 시 기준점)를 조회합니다.")
    @GetMapping("/logs/{logId}")
    public ResponseEntity<PauseLogDto.Response> getLogDetail(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId) {
        PauseLogDto.Response response = pauseLogService.getLogDetail(logId, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * [PUT] 로그 내용 수정
     */
    @Operation(summary = "로그 수정", description = "자신이 작성한 로그의 코멘트나 공개 여부를 수정합니다.")
    @PutMapping("/logs/{logId}")
    /*
     * [오류 교정 6번 - 요청 검증 적용 예정 위치]
     * 역할: UpdateRequest에 추가할 pageNum 최소값 등의 Bean Validation을 실행한다.
     * 기존 API 경로와 서비스 호출은 유지하고 request 매개변수에 @Valid만 추가한다.
     */
    public ResponseEntity<String> updateLog(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody PauseLogDto.UpdateRequest request) {
        pauseLogService.updateLog(logId, userId, request);
        return ResponseEntity.ok("로그가 성공적으로 수정되었습니다.");
    }

    /**
     * [DELETE] 로그 삭제 (Soft Delete)
     */
    @Operation(summary = "로그 삭제", description = "자신이 작성한 로그를 삭제합니다. (실제 데이터는 보존)")
    @DeleteMapping("/logs/{logId}")
    public ResponseEntity<String> deleteLog(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId) {
        pauseLogService.deleteLog(logId, userId);
        return ResponseEntity.ok("로그가 삭제 처리되었습니다.");
    }
}
