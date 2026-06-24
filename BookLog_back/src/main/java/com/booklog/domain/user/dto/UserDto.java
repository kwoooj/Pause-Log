package com.booklog.domain.user.dto;

import com.booklog.domain.user.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public class UserDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "회원 가입 요청")
    public static class SignupRequest {
        @NotBlank(message = "사용자 아이디는 필수입니다.")
        @Size(min = 4, max = 20, message = "아이디는 4~20자여야 합니다.")
        @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "아이디는 영문·숫자만 사용 가능합니다.")
        @Schema(description = "사용자 아이디", example = "booklover123")
        private String userId;

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Schema(description = "비밀번호", example = "password123!")
        private String password;

        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Pattern(
            regexp = "^[^@\\s]+@[a-zA-Z0-9]([a-zA-Z0-9\\-]*[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9\\-]*[a-zA-Z0-9])?)*\\.[a-zA-Z]{2,}$",
            message = "유효한 도메인이 포함된 이메일을 입력해주세요. (예: user@gmail.com)"
        )
        @Schema(description = "이메일", example = "user@booklog.com")
        private String email;

        @NotBlank(message = "닉네임은 필수입니다.")
        @Schema(description = "닉네임", example = "활자중독자")
        private String nickname;

        public User toEntity(String encodedPassword) {
            return User.builder()
                    .userId(userId)
                    .password(encodedPassword)
                    .email(email)
                    .nickname(nickname)
                    .isDeleted(false)
                    .build();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "로그인 요청")
    public static class LoginRequest {
        @NotBlank(message = "사용자 아이디는 필수입니다.")
        private String userId;

        @NotBlank(message = "비밀번호는 필수입니다.")
        private String password;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "로그인 응답")
    public static class LoginResponse {
        private String accessToken;
        private String userId;
        private String nickname;
        private String profileImage;
        private String bio;
        /** 가입 경로: LOCAL, KAKAO, NAVER */
        private String provider;
        /**
         * 소셜 로그인 최초 가입 여부
         * true  → 이번 요청으로 신규 가입된 소셜 회원 (프론트에서 프로필 보완 단계로 이동)
         * false → 기존 계정 로그인 (일반 홈으로 이동)
         */
        private boolean isNewUser;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "회원 정보 수정 요청")
    public static class UpdateRequest {
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Pattern(
            regexp = "^$|^[^@\\s]+@[a-zA-Z0-9]([a-zA-Z0-9\\-]*[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9\\-]*[a-zA-Z0-9])?)*\\.[a-zA-Z]{2,}$",
            message = "유효한 도메인이 포함된 이메일을 입력해주세요. (예: user@gmail.com)"
        )
        private String email;
        private String nickname;
        private String profileImage;
        private String bio;
        private String currentPassword;
        private String newPassword;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "비밀번호 찾기 요청")
    public static class FindPasswordRequest {
        @NotBlank(message = "아이디는 필수입니다.")
        @Schema(description = "사용자 아이디", example = "booklover123")
        private String userId;

        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Schema(description = "가입 시 등록한 이메일", example = "user@naver.com")
        private String email;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "비밀번호 재설정 요청")
    public static class ResetPasswordRequest {
        @NotBlank(message = "토큰은 필수입니다.")
        @Schema(description = "재설정 토큰 (이메일 링크의 token 파라미터)")
        private String token;

        @NotBlank(message = "새 비밀번호는 필수입니다.")
        @Pattern(regexp = "^(?=.*[a-zA-Z])(?=.*\\d).{8,}$",
                 message = "비밀번호는 8자 이상 영문+숫자 조합이어야 합니다.")
        @Schema(description = "새 비밀번호", example = "newPass123")
        private String newPassword;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "회원 탈퇴 요청")
    public static class WithdrawRequest {
        /** 일반 회원만 필요. 소셜 로그인 회원은 null 가능. */
        @Schema(description = "현재 비밀번호 (소셜 로그인 회원은 생략 가능)", example = "password123!")
        private String password;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "회원 정보 응답")
    public static class Response {
        private String userId;
        private String email;
        private String nickname;
        private String profileImage;
        private String bio;

        private String provider;

        public Response(User user) {
            this.userId = user.getUserId();
            this.email = user.getEmail();
            this.nickname = user.getNickname();
            this.profileImage = user.getProfileImage();
            this.bio = user.getBio();
            this.provider = user.getProvider();
        }
    }
}
