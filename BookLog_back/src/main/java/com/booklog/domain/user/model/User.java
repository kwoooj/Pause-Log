package com.booklog.domain.user.model;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 회원(User) 도메인 엔티티
 * DB의 'users' 테이블과 매핑되며, 회원의 상태 정보를 담습니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    
    private String userId;       // 회원 고유 ID (PK)
    private String password;     // 암호화된 비밀번호 (소셜 로그인 시 null)
    private String email;        // 이메일 주소
    private String nickname;     // 활동 닉네임
    private String profileImage; // 프로필 이미지 URL
    private String bio;          // 한 줄 소개
    private boolean isDeleted;   // 소프트 딜리트(회원 탈퇴) 여부 (기본값: false)
    private String provider;     // 인증 제공자: LOCAL / KAKAO / NAVER
    private String providerId;   // 소셜 플랫폼의 사용자 고유 ID
    private LocalDateTime createdAt; // 가입 일시

    /**
     * 회원 정보 수정 비즈니스 로직
     * (엔티티 내부에 데이터 변경 로직을 두어 객체지향적으로 관리합니다)
     */
    public void updateProfile(String email, String nickname, String profileImage, String bio) {
        if (email != null && !email.isBlank()) { this.email = email; }
        if (nickname != null && !nickname.isBlank()) { this.nickname = nickname; }
        if (profileImage != null) { this.profileImage = profileImage; }
        if (bio != null) { this.bio = bio; }
    }

    public void changePassword(String encodedNewPassword) {
        this.password = encodedNewPassword;
    }

    /**
     * 회원 탈퇴 처리 (Soft Delete)
     * 실제 DB에서 삭제하지 않고 상태값만 변경하여 작성한 로그(PauseLog)가 증발하지 않도록 보호합니다.
     */
    public void withdraw() {
        this.isDeleted = true;
    }
}