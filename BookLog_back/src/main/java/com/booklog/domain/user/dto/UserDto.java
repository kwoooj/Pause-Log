package com.booklog.domain.user.dto;

import com.booklog.domain.user.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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
        @Schema(description = "사용자 아이디", example = "booklover123")
        private String userId;

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Schema(description = "비밀번호", example = "password123!")
        private String password;

        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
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
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "회원 정보 수정 요청")
    public static class UpdateRequest {
        @Email(message = "올바른 이메일 형식이 아닙니다.")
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
    @Schema(description = "회원 탈퇴 요청")
    public static class WithdrawRequest {
        @NotBlank(message = "비밀번호는 필수입니다.")
        @Schema(description = "현재 비밀번호", example = "password123!")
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

        public Response(User user) {
            this.userId = user.getUserId();
            this.email = user.getEmail();
            this.nickname = user.getNickname();
            this.profileImage = user.getProfileImage();
            this.bio = user.getBio();
        }
    }
}
