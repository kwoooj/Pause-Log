package com.booklog.domain.community.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.community.dto.CommunityDto;
import com.booklog.domain.community.service.CommunityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(
        name = "Home API",
        description = "메인 화면용 인기 콘텐츠 API")
@RestController
@RequestMapping("/api/v1/home")
@RequiredArgsConstructor
public class HomeController {

    private final CommunityService communityService;

    @Operation(
            summary = "이주의 문장 Top 5",
            description = "최근 7일 동안 발생한 좋아요 수를 기준으로 로그 Top 5를 반환합니다.")
    @GetMapping("/quotes")
    public ResponseEntity<List<CommunityDto.WeeklyQuoteResponse>> getWeeklyQuotes() {
        return ResponseEntity.ok(communityService.getWeeklyQuotes());
    }
}
