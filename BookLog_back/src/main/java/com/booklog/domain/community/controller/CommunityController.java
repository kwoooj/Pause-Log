package com.booklog.domain.community.controller;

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
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.community.dto.CommunityDto;
import com.booklog.domain.community.service.CommunityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Community API", description = "퍼즈 로그 댓글, 좋아요 및 유사 기록 매칭 API")
@RestController
@RequestMapping("/api/v1/logs/{logId}")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;

    @Operation(summary = "댓글 목록 조회")
    @GetMapping("/comments")
    public ResponseEntity<List<CommunityDto.CommentResponse>> getComments(@PathVariable("logId") Integer logId) {
        return ResponseEntity.ok(communityService.getComments(logId));
    }

    @Operation(summary = "댓글 작성")
    @PostMapping("/comments")
    public ResponseEntity<CommunityDto.CommentResponse> addComment(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CommunityDto.CommentRequest request) {
        CommunityDto.CommentResponse response = communityService.addComment(logId, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /*
     * [작업 실행 순서 6.4 - 완성 코드: 댓글 수정 API 엔드포인트]
     * 역할: 로그인 사용자가 본인이 작성한 댓글의 content만 수정하도록 PUT 경로를 제공한다.
     * 기능: 기존 CommentRequest를 재사용하고, 수정 성공 시 최신 CommentResponse를 반환해 프런트가 해당 댓글만 교체할 수 있게 한다.
     * 적용 코드:
     * import org.springframework.web.bind.annotation.PutMapping;
     */
    @Operation(summary = "댓글 수정")
    @PutMapping("/comments/{commentId}")
    public ResponseEntity<CommunityDto.CommentResponse> updateComment(
            @PathVariable("logId") Integer logId,
            @PathVariable("commentId") Integer commentId,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CommunityDto.CommentRequest request) {
        CommunityDto.CommentResponse response = communityService.updateComment(commentId, userId, request);
        return ResponseEntity.ok(response);
    }
    
    @Operation(summary = "댓글 삭제")
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<String> deleteComment(
            @PathVariable("logId") Integer logId, // URL 일관성을 위한 파라미터 (로직에선 생략 가능)
            @PathVariable("commentId") Integer commentId,
            @AuthenticationPrincipal String userId) {
        communityService.deleteComment(commentId, userId);
        return ResponseEntity.ok("댓글이 삭제되었습니다.");
    }

    @Operation(summary = "좋아요 토글 (On/Off)", description = "호출 시마다 좋아요가 추가되거나 취소됩니다.")
    @PostMapping("/likes")
    public ResponseEntity<CommunityDto.LikeResponse> toggleLike(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId) {
        CommunityDto.LikeResponse response = communityService.toggleLike(logId, userId);
        return ResponseEntity.ok(response);
    }

    /*
     * [작업 순서 6 - 매칭 조회 변경 위치]
     * 역할: 인증 사용자 ID를 서비스에 전달하여 본인 로그의 매칭 결과만 조회하도록 한다.
     * 기존 GET /api/v1/logs/{logId}/matches 경로와 응답 타입은 유지한다.
     */
    @Operation(
            summary = "유사 로그 매칭 조회",
            description = "포함 유사도로 연결된 타인의 기록 목록을 조회합니다.")
    @GetMapping("/matches")
    public ResponseEntity<List<CommunityDto.MatchResponse>> getMatches(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(communityService.getMatchedLogs(logId, userId));
    }

    @Operation(
            summary = "유사 로그 매칭 갱신",
            description = "현재 로그인 사용자의 로그를 기준으로 유사 로그 매칭을 재계산합니다.")
    @PostMapping("/matches/refresh")
    public ResponseEntity<List<CommunityDto.MatchResponse>> refreshMatches(
            @PathVariable("logId") Integer logId,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(communityService.refreshMatchedLogs(logId, userId));
    }
   
}
