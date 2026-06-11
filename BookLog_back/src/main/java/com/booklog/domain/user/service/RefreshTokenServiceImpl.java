package com.booklog.domain.user.service;

import com.booklog.domain.user.dao.RefreshTokenDao;
import com.booklog.domain.user.model.RefreshToken;
import com.booklog.global.security.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenDao refreshTokenDao;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    @Transactional
    public String issue(String userId) {
        String rawToken = jwtTokenProvider.createRefreshToken(userId);
        String hash = sha256(rawToken);
        refreshTokenDao.insert(RefreshToken.builder()
                .userId(userId)
                .tokenHash(hash)
                .expiresAt(jwtTokenProvider.getRefreshTokenExpiry())
                .build());
        return rawToken;
    }

    @Override
    @Transactional
    public String rotate(String rawRefreshToken, HttpServletResponse response) {
        String hash = sha256(rawRefreshToken);
        RefreshToken stored = refreshTokenDao.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 Refresh Token입니다."));

        refreshTokenDao.revokeByTokenHash(hash);

        String newRaw = issue(stored.getUserId());
        attachCookie(response, newRaw);

        return jwtTokenProvider.createToken(stored.getUserId());
    }

    @Override
    @Transactional
    public void revokeAll(String userId) {
        refreshTokenDao.revokeAllByUserId(userId);
    }

    public static void attachCookie(HttpServletResponse response, String rawToken) {
        Cookie cookie = new Cookie("refreshToken", rawToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // 배포 시 true로 변경
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(cookie);
    }

    public static void clearCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("refreshToken", "");
        cookie.setHttpOnly(true);
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("토큰 해싱 실패", e);
        }
    }
}
