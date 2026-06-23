package com.booklog.domain.user.controller;

import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.service.OAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 카카오 / 네이버 간편로그인 OAuth 2.0 Authorization Code Flow 엔드포인트
 *
 * 흐름:
 *  1. 프론트 → GET /authorize?provider=kakao  → 서버가 인가 URL + state 쿠키 반환
 *  2. 프론트 → 카카오/네이버 인가 페이지로 이동
 *  3. 카카오/네이버 → 프론트 /oauth/{provider}/callback?code=&state= 로 리다이렉트
 *  4. 프론트 → POST /callback { code, state } → 서버가 JWT 발급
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
}
