package com.booklog.domain.user.model;

/**
 * 소셜 로그인 제공자
 * DB의 users.provider 컬럼 값과 대응합니다.
 */
public enum OAuthProvider {
    LOCAL,  // 일반 회원가입
    KAKAO,  // 카카오 간편로그인
    NAVER   // 네이버 간편로그인
}
