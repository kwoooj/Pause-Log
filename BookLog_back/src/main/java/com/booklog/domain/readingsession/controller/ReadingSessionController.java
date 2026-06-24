package com.booklog.domain.readingsession.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.readingsession.dto.ReadingSessionDto;
import com.booklog.domain.readingsession.service.ReadingSessionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "ReadingSession API", description = "읽기 세션(타이머/스톱워치) 기록 API")
@RestController
@RequestMapping("/api/v1/reading-sessions")
@RequiredArgsConstructor
public class ReadingSessionController {

    private final ReadingSessionService readingSessionService;

    @Operation(summary = "읽기 세션 저장",
               description = "독서 타이머 종료 시 읽은 페이지·시간을 저장하고, 스트릭/히트맵을 갱신합니다.")
    @PostMapping
    public ResponseEntity<Void> saveSession(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody ReadingSessionDto.CreateRequest request) {
        readingSessionService.saveSession(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(summary = "내 읽기 세션 목록 조회",
               description = "최근 읽기 세션 기록을 최신순으로 반환합니다.")
    @GetMapping("/me")
    public ResponseEntity<List<ReadingSessionDto.Response>> getMyReadingSessions(
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "size", defaultValue = "30") int size) {
        List<ReadingSessionDto.Response> result = readingSessionService.getMyReadingSessions(userId, size);
        return ResponseEntity.ok(result);
    }
}
