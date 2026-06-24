package com.booklog.domain.user.service;

import com.booklog.domain.user.dao.UserDao;
import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.model.User;
import com.booklog.global.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordResetMailService passwordResetMailService;

    @Value("${file.upload.profile-images:${user.home}/booklog-uploads/profile-images}")
    private String uploadDir;

    @Value("${app.reset-password.token-expiry-minutes}")
    private int tokenExpiryMinutes;

    @Override
    @Transactional
    public void signUp(UserDto.SignupRequest request) {
        if (userDao.existsByUserId(request.getUserId())) {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        }
        if (userDao.existsByEmailExcluding(request.getEmail(), null)) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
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
                .provider(user.getProvider() != null ? user.getProvider() : "LOCAL")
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

        boolean isSocial = user.getProvider() != null && !"LOCAL".equals(user.getProvider());

        // 소셜 로그인 회원은 비밀번호 변경 불가 (password 컬럼이 null)
        if (!isSocial && request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            if (request.getCurrentPassword() == null ||
                !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new IllegalArgumentException("현재 비밀번호가 올바르지 않습니다.");
            }
            if (request.getNewPassword().length() < 8) {
                throw new IllegalArgumentException("비밀번호는 8자 이상이어야 합니다.");
            }
            userDao.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
        }

        // 소셜 로그인 회원은 이메일 변경 불가
        // — 소셜 플랫폼 연동 계정의 이메일은 해당 플랫폼에서만 변경 가능하며,
        //   서비스 내에서 임의로 바꾸면 재로그인 시 이메일 불일치가 발생할 수 있음
        String emailToUpdate = request.getEmail();
        if (isSocial) {
            emailToUpdate = null; // 소셜 회원은 이메일 업데이트 skip
        } else if (emailToUpdate != null && !emailToUpdate.isBlank()) {
            if (userDao.existsByEmailExcluding(emailToUpdate, userId)) {
                throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
            }
        }

        user.updateProfile(emailToUpdate, request.getNickname(),
                           request.getProfileImage(), request.getBio());
        userDao.updateUser(user);
        return new UserDto.Response(user);
    }

    @Override
    @Transactional
    public void withdrawUser(String userId, String password) {
        validateAuthenticatedUser(userId);
        User user = userDao.selectUserById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));

        // 일반(LOCAL) 회원만 비밀번호 검증, 소셜 로그인 회원은 생략
        boolean isSocial = user.getProvider() != null && !"LOCAL".equals(user.getProvider());
        if (!isSocial) {
            if (password == null || password.isBlank()) {
                throw new IllegalArgumentException("비밀번호를 입력해주세요.");
            }
            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new IllegalArgumentException("비밀번호가 올바르지 않습니다.");
            }
        }

        userDao.deleteUser(user.getUserId());
    }

    @Override
    @Transactional
    public String uploadProfileImage(String userId, MultipartFile file) {
        validateAuthenticatedUser(userId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("업로드할 파일이 없습니다.");
        }
        String originalFilename = file.getOriginalFilename();
        String ext = (originalFilename != null && originalFilename.contains("."))
                ? originalFilename.substring(originalFilename.lastIndexOf('.'))
                : ".jpg";
        String savedFilename = UUID.randomUUID().toString() + ext;

        String imageUrl = "/uploads/profile-images/" + savedFilename;
        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(savedFilename));
        } catch (IOException e) {
            throw new RuntimeException("파일 저장에 실패했습니다.", e);
        }
        // 파일 저장 성공 후 DB의 profile_image 컬럼도 즉시 갱신
        userDao.updateProfileImage(userId, imageUrl);
        return imageUrl;
    }

    @Override
    public boolean isUserIdTaken(String userId) {
        return userDao.existsByUserId(userId);
    }

    @Override
    public boolean isEmailTaken(String email, String excludeUserId) {
        return userDao.existsByEmailExcluding(email, excludeUserId);
    }

    @Override
    public boolean isNicknameTaken(String nickname, String excludeUserId) {
        return userDao.existsByNicknameExcluding(nickname, excludeUserId);
    }

    @Override
    @Transactional
    public boolean verifyUserForPasswordReset(String userId, String email) {
        return userDao.selectUserByUserIdAndEmail(userId, email)
                .filter(user -> user.getPassword() != null)  // 소셜 전용 계정 차단
                .map(user -> {
                    String token = UUID.randomUUID().toString();
                    LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(tokenExpiryMinutes);
                    userDao.updateResetToken(user.getUserId(), token, expiresAt);
                    try {
                        passwordResetMailService.sendResetLink(user.getEmail(), token);
                    } catch (Exception e) {
                        // 메일 발송 실패는 로그에만 남기고 흐름은 계속 진행
                        // (클라이언트에 계정 존재 여부가 노출되지 않도록 동일 응답 유지)
                        log.warn("[비밀번호 재설정] 메일 발송 실패 - userId: {}, error: {}", userId, e.getMessage());
                    }
                    return true;
                })
                .orElse(false);
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        User user = userDao.selectUserByResetToken(token)
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않거나 만료된 링크입니다."));
        userDao.updatePassword(user.getUserId(), passwordEncoder.encode(newPassword));
        userDao.clearResetToken(user.getUserId());
    }

    private void validateAuthenticatedUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("인증된 사용자 정보가 없습니다.");
        }
    }
}
