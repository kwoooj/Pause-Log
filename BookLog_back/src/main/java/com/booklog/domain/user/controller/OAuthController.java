package com.booklog.domain.user.controller;

import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.service.OAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 카카오 / 네이버 간편로그인 OAuth 2.0 Authorization Code Flow 엔드포인트
 *
 * [로그인 흐름]
 *  1. 프론트 → GET /{provider}/authorize          → 서버: 인가 URL + state 쿠키 반환
 *  2. 프론트 → 카카오/네이버 인가 페이지로 이동
 *  3. 카카오/네이버 → 프론트 /oauth/{provider}/callback?code=&state= 리다이렉트
 *  4. 프론트 → POST /{provider}/callback { code, state } → 서버: JWT 발급
 *
 * [소셜 회원탈퇴 재인증 흐름]
 *  1. 프론트 → GET /{provider}/reauth-withdraw-authorize (JWT 필요)
 *             → 서버: 재인증 URL + reauth-state 쿠키 반환
 *  2. 프론트 → 카카오/네이버 인가 페이지로 이동
 *  3. 카카오/네이버 → 프론트 /oauth/{provider}/reauth-withdraw/callback?code=&state= 리다이렉트
 *  4. 프론트 → POST /{provider}/reauth-withdraw-callback { code, state } (JWT 필요)
 *             → 서버: providerId 검증 + 연동 해제 + DB soft-delete
 */
@Tag(name = "OAuth API", description = "카카오 / 네이버 간편로그인")
@RestController
@RequestMapping("/api/v1/auth/oauth")
@RequiredArgsConstructor
public class OAuthController {

    private final OAuthService oAuthService;

    /**
     * OAuth 인가 URL 발급
     * 응답: { "authorizationUrl": "https://kauth.kakao.com/oauth/authorize?..." }
     */
    @Operation(summary = "OAuth 인가 URL 발급", description = "provider: kakao | naver")
    @GetMapping("/{provider}/authorize")
    public ResponseEntity<Map<String, String>> authorize(
            @PathVariable String provider,
            HttpServletResponse response) {

        String url = oAuthService.getAuthorizationUrl(provider, response);
        return ResponseEntity.ok(Map.of("authorizationUrl", url));
    }

    /**
     * OAuth 콜백 처리 (code + state 수신 후 JWT 발급)
     * 요청 바디: { "code": "...", "state": "..." }
     * 응답: LoginResponse (accessToken + 사용자 정보)
     */
    @Operation(summary = "OAuth 콜백 처리 (JWT 발급)")
    @PostMapping("/{provider}/callback")
    public ResponseEntity<UserDto.LoginResponse> callback(
            @PathVariable String provider,
            @RequestBody Map<String, String> body,
            HttpServletRequest request,
            HttpServletResponse response) {

        String code  = body.get("code");
        String state = body.get("state");

        if (code == null || code.isBlank() || state == null || state.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        UserDto.LoginResponse loginResponse =
                oAuthService.processCallback(provider, code, state, request, response);

        return ResponseEntity.ok(loginResponse);
    }

    // ── 소셜 회원탈퇴 재인증 ─────────────────────────────────

    /**
     * 소셜 탈퇴 재인증 URL 발급 (로그인 필요)
     * 응답: { "authorizationUrl": "https://kauth.kakao.com/oauth/authorize?..." }
     */
    @Operation(summary = "소셜 탈퇴 재인증 URL 발급",
               description = "로그인된 소셜 회원이 탈퇴하기 전 본인 확인용 재인증 URL을 요청합니다. provider: kakao | naver")
    @GetMapping("/{provider}/reauth-withdraw-authorize")
    public ResponseEntity<Map<String, String>> reauthWithdrawAuthorize(
            @PathVariable String provider,
            @AuthenticationPrincipal String currentUserId,
            HttpServletResponse response) {

        if (currentUserId == null || currentUserId.isBlank()) {
            return ResponseEntity.status(401).build();
        }

        String url = oAuthService.getReauthWithdrawUrl(provider, currentUserId, response);
        return ResponseEntity.ok(Map.of("authorizationUrl", url));
    }

    /**
     * 소셜 탈퇴 재인증 콜백 처리 (로그인 필요)
     * 요청 바디: { "code": "...", "state": "..." }
     * 응답: 200 OK (탈퇴 완료 메시지)
     */
    @Operation(summary = "소셜 탈퇴 재인증 콜백 처리",
               description = "재인증 완료 후 providerId 검증 → 소셜 연동 해제 → 회원 탈퇴를 순서대로 처리합니다.")
    @PostMapping("/{provider}/reauth-withdraw-callback")
    public ResponseEntity<Map<String, String>> reauthWithdrawCallback(
            @PathVariable String provider,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal String currentUserId,
            HttpServletRequest request,
            HttpServletResponse response) {

        if (currentUserId == null || currentUserId.isBlank()) {
            return ResponseEntity.status(401).build();
        }

        String code  = body.get("code");
        String state = body.get("state");

        if (code == null || code.isBlank() || state == null || state.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        oAuthService.processReauthWithdraw(provider, code, state, currentUserId, request, response);

        return ResponseEntity.ok(Map.of("message", "회원 탈퇴가 정상적으로 처리되었습니다."));
    }
}
