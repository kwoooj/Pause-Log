package com.booklog.domain.user.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 카카오 / 네이버 사용자 정보를 통일된 형태로 담는 DTO
 */
@Getter
@Builder
public class OAuthUserInfo {
    private final String providerId;    // 플랫폼 고유 사용자 ID
    private final String email;         // 이메일 (없을 수 있음)
    private final String nickname;      // 표시 이름
    private final String profileImage;  // 프로필 이미지 URL
}
