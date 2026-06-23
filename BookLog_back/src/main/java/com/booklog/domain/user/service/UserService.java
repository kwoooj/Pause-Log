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
}
