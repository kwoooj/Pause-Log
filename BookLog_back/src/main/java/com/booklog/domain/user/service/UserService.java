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
}
