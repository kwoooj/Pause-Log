package com.booklog.domain.user.controller;

import com.booklog.domain.user.dto.AuthDto;
import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.service.RefreshTokenService;
import com.booklog.domain.user.service.RefreshTokenServiceImpl;
import com.booklog.domain.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth API", description = "인증 (회원가입 / 로그인 / 토큰 갱신 / 로그아웃)")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;

    @Operation(summary = "회원가입")
    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody UserDto.SignupRequest request) {
        userService.signUp(request);
        return ResponseEntity.ok("회원가입이 완료되었습니다.");
    }

    @Operation(summary = "로그인")
    @PostMapping("/login")
    public ResponseEntity<UserDto.LoginResponse> login(
            @Valid @RequestBody UserDto.LoginRequest request,
            HttpServletResponse response) {
        UserDto.LoginResponse loginResponse = userService.login(request);
        String rawRefreshToken = refreshTokenService.issue(request.getUserId());
        RefreshTokenServiceImpl.attachCookie(response, rawRefreshToken);
        return ResponseEntity.ok(loginResponse);
    }

    @Operation(summary = "Access Token 갱신 (Refresh Token Rotation)")
    @PostMapping("/refresh")
    public ResponseEntity<AuthDto.TokenResponse> refresh(
            HttpServletRequest request,
            HttpServletResponse response) {
        String rawRefreshToken = extractRefreshCookie(request);
        if (rawRefreshToken == null) {
            return ResponseEntity.status(401).build();
        }
        String newAccessToken = refreshTokenService.rotate(rawRefreshToken, response);
        return ResponseEntity.ok(new AuthDto.TokenResponse(newAccessToken));
    }

    @Operation(summary = "비밀번호 찾기 — 아이디·이메일 확인 및 재설정 링크 발송")
    @PostMapping("/find-password")
    public ResponseEntity<String> findPassword(@Valid @RequestBody UserDto.FindPasswordRequest request) {
        boolean matched = userService.verifyUserForPasswordReset(request.getUserId(), request.getEmail());
        if (!matched) {
            return ResponseEntity.status(404).body("일치하는 회원 정보가 없습니다.");
        }
        return ResponseEntity.ok("이메일을 확인해주세요.");
    }

    @Operation(summary = "비밀번호 재설정 — 토큰 검증 후 비밀번호 변경")
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody UserDto.ResetPasswordRequest request) {
        userService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok("비밀번호가 변경되었습니다.");
    }

    @Operation(summary = "로그아웃")
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @AuthenticationPrincipal String userId,
            HttpServletResponse response) {
        refreshTokenService.revokeAll(userId);
        RefreshTokenServiceImpl.clearCookie(response);
        return ResponseEntity.ok("로그아웃 처리되었습니다.");
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie c : request.getCookies()) {
            if ("refreshToken".equals(c.getName())) return c.getValue();
        }
        return null;
    }
}
