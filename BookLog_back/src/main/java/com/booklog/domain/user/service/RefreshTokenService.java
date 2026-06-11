package com.booklog.domain.user.service;

import jakarta.servlet.http.HttpServletResponse;

public interface RefreshTokenService {
    String issue(String userId);
    String rotate(String rawRefreshToken, HttpServletResponse response);
    void revokeAll(String userId);
}
