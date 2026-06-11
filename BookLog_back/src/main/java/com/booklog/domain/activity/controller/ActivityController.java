package com.booklog.domain.activity.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.activity.dto.ActivityDto;
import com.booklog.domain.activity.service.ActivityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@Validated // 클래스 레벨에 필수 추가
@Tag(name = "Activity API", description = "마이페이지 독서 활동 통계(스트릭, 히트맵) API")
@RestController
@RequestMapping("/api/v1/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @Operation(summary = "내 독서 스트릭 조회", description = "나의 연속 기록 일수와 역대 최고 기록을 조회합니다.")
    @GetMapping("/streaks")
    public ResponseEntity<ActivityDto.StreakResponse> getMyStreak(
            @AuthenticationPrincipal String userId) {
        ActivityDto.StreakResponse response = activityService.getMyStreak(userId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "독서 히트맵 데이터 조회", description = "특정 연/월의 일자별 퍼즈 로그 작성 카운트를 조회합니다. (잔디밭 UI용)")
    @GetMapping("/heatmap")
    public ResponseEntity<List<ActivityDto.HeatmapResponse>> getHeatmap(
            @AuthenticationPrincipal String userId,
            @RequestParam("year") @Min(2000) int year, // 2000년 이상만 허용
            @RequestParam("month") @Min(1) @Max(12) int month) { // 1~12월만 허용
            
        List<ActivityDto.HeatmapResponse> response = activityService.getMonthlyHeatmap(userId, year, month);
        return ResponseEntity.ok(response);
    }
}