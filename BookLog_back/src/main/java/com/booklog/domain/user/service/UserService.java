package com.booklog.domain.user.service;

import com.booklog.domain.user.dto.UserDto;

public interface UserService {

    void signUp(UserDto.SignupRequest request);

    UserDto.LoginResponse login(UserDto.LoginRequest request);

    UserDto.Response getMyInfo(String userId);

    UserDto.Response updateMyInfo(String userId, UserDto.UpdateRequest request);

    void withdrawUser(String userId);
}
