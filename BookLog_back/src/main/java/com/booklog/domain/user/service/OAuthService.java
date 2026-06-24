package com.booklog.domain.user.service;

import com.booklog.domain.user.dto.UserDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface OAuthService {

    /**
     * OAuth 인가 URL 반환 + state 쿠키 설정
     *
     * @param provider "kakao" | "naver"
     * @param response state 쿠키를 심기 위한 HttpServletResponse
     * @return 사용자를 리다이렉트할 OAuth 인가 URL
     */
    String getAuthorizationUrl(String provider, HttpServletResponse response);

    /**
     * Authorization Code 콜백 처리
     * state 검증 → 토큰 교환 → 사용자 정보 조회 → 자동 가입/로그인 → JWT 발급
     *
     * @param provider "kakao" | "naver"
     * @param code     OAuth 서버에서 받은 authorization code
     * @param state    CSRF 방지용 state (URL 파라미터)
     * @param request  state 쿠키 검증에 사용
     * @param response state 쿠키 삭제 + refresh token 쿠키 설정
     */
    UserDto.LoginResponse processCallback(
            String provider,
            String code,
            String state,
            HttpServletRequest request,
            HttpServletResponse response);

    /**
     * 소셜 회원탈퇴용 재인증 URL 반환 + reauth-state 쿠키 설정
     * 기존 로그인용 state 쿠키(oauth_state)와 별도 쿠키(oauth_reauth_state)를 사용해 충돌 방지
     *
     * @param provider      "kakao" | "naver"
     * @param currentUserId JWT에서 추출한 현재 로그인 유저 ID (재인증 대상 검증에 사용)
     * @param response      reauth-state 쿠키를 심기 위한 HttpServletResponse
     * @return 사용자를 리다이렉트할 OAuth 인가 URL
     */
    String getReauthWithdrawUrl(String provider, String currentUserId, HttpServletResponse response);

    /**
     * 소셜 회원탈퇴 재인증 콜백 처리
     * state 검증 → 토큰 교환 → providerId 일치 확인 → 소셜 연동 해제 → DB soft-delete
     *
     * @param provider      "kakao" | "naver"
     * @param code          OAuth 서버에서 받은 authorization code
     * @param state         CSRF 방지용 state (URL 파라미터)
     * @param currentUserId JWT에서 추출한 현재 로그인 유저 ID
     * @param request       reauth-state 쿠키 검증에 사용
     * @param response      reauth-state 쿠키 삭제에 사용
     */
    void processReauthWithdraw(
            String provider,
            String code,
            String state,
            String currentUserId,
            HttpServletRequest request,
            HttpServletResponse response);
}
