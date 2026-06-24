package com.booklog.domain.user.service;

import com.booklog.domain.user.dto.UserDto;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    void signUp(UserDto.SignupRequest request);

    UserDto.LoginResponse login(UserDto.LoginRequest request);

    UserDto.Response getMyInfo(String userId);

    UserDto.Response updateMyInfo(String userId, UserDto.UpdateRequest request);

    void withdrawUser(String userId, String password);

    String uploadProfileImage(String userId, MultipartFile file);

    boolean isUserIdTaken(String userId);

    /**
     * 이메일 사용 여부 확인.
     * excludeUserId 가 null/빈값이면 전체 조회(회원가입용),
     * 값이 있으면 해당 유저를 제외(프로필 수정용).
     */
    boolean isEmailTaken(String email, String excludeUserId);

    boolean isNicknameTaken(String nickname, String excludeUserId);

    /**
     * 비밀번호 찾기 Step 1: userId + email 일치 여부 확인.
     * 소셜 전용 계정(password=null)이거나 일치하는 계정이 없으면 false 반환.
     * 보안상 컨트롤러에서 결과 무관하게 동일 응답을 반환한다.
     */
    boolean verifyUserForPasswordReset(String userId, String email);

    /** 비밀번호 재설정 Step 3: 토큰 검증 후 비밀번호 변경 */
    void resetPassword(String token, String newPassword);
}
