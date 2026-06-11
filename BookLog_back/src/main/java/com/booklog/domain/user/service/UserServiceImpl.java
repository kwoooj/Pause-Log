package com.booklog.domain.user.service;

import com.booklog.domain.user.dao.UserDao;
import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.model.User;
import com.booklog.global.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    @Transactional
    public void signUp(UserDto.SignupRequest request) {
        if (userDao.existsByUserId(request.getUserId())) {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        }

        User user = request.toEntity(passwordEncoder.encode(request.getPassword()));
        userDao.insertUser(user);
    }

    @Override
    public UserDto.LoginResponse login(UserDto.LoginRequest request) {
        User user = userDao.selectUserById(request.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        return UserDto.LoginResponse.builder()
                .accessToken(jwtTokenProvider.createToken(user.getUserId()))
                .userId(user.getUserId())
                .nickname(user.getNickname())
                .profileImage(user.getProfileImage())
                .bio(user.getBio())
                .build();
    }

    @Override
    public UserDto.Response getMyInfo(String userId) {
        validateAuthenticatedUser(userId);
        User user = userDao.selectUserById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));
        return new UserDto.Response(user);
    }

    @Override
    @Transactional
    public UserDto.Response updateMyInfo(String userId, UserDto.UpdateRequest request) {
        validateAuthenticatedUser(userId);
        User user = userDao.selectUserById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));

        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            if (request.getCurrentPassword() == null ||
                !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new IllegalArgumentException("현재 비밀번호가 올바르지 않습니다.");
            }
            if (request.getNewPassword().length() < 8) {
                throw new IllegalArgumentException("비밀번호는 8자 이상이어야 합니다.");
            }
            userDao.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
        }

        user.updateProfile(request.getEmail(), request.getNickname(),
                           request.getProfileImage(), request.getBio());
        userDao.updateUser(user);
        return new UserDto.Response(user);
    }

    @Override
    @Transactional
    public void withdrawUser(String userId) {
        validateAuthenticatedUser(userId);
        User user = userDao.selectUserById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));
        userDao.deleteUser(user.getUserId());
    }

    private void validateAuthenticatedUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("인증된 사용자 정보가 없습니다.");
        }
    }
}
