package com.booklog.domain.user.dao;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.booklog.domain.user.model.User;

/**
 * MyBatis User Mapper 인터페이스
 */
@Mapper
public interface UserDao {
    
    // 회원 가입 (Insert)
    void insertUser(User user);
    
    Optional<User> selectUserById(String userId);
    
    Optional<User> selectUserByEmail(String email); // 로그인 시 이메일 조회용
    
    // 중복 체크용 ID 조회 (탈퇴한 유저 포함 전체 조회)
    boolean existsByUserId(String userId);

    // 이메일 중복 체크 (excludeUserId 가 null·빈값이면 전체 조회, 있으면 해당 유저 제외)
    boolean existsByEmailExcluding(@Param("email") String email,
                                   @Param("excludeUserId") String excludeUserId);

    // 닉네임 중복 체크 (excludeUserId 가 null·빈값이면 전체 조회, 있으면 해당 유저 제외)
    boolean existsByNicknameExcluding(@Param("nickname") String nickname,
                                      @Param("excludeUserId") String excludeUserId);
    
    // 회원 정보 수정 (Update)
    void updateUser(User user);
    
    // 비밀번호 단독 업데이트
    void updatePassword(@Param("userId") String userId, @Param("password") String password);

    // 프로필 이미지 URL 단독 업데이트
    void updateProfileImage(@Param("userId") String userId, @Param("profileImage") String profileImage);

    // 회원 탈퇴 (Soft Delete - Update is_deleted = true)
    void deleteUser(String userId);

    // ── 소셜 로그인 전용 ──────────────────────────────────────

    /** provider + providerId 로 기존 소셜 계정 조회 */
    Optional<User> selectUserByProviderAndProviderId(
            @Param("provider") String provider,
            @Param("providerId") String providerId);

    /** 소셜 로그인 최초 가입 (password 없이 삽입) */
    void insertSocialUser(User user);

    // ── 비밀번호 찾기 ──────────────────────────────────────

    /** userId + email 동시 조건으로 활성 유저 조회 */
    Optional<User> selectUserByUserIdAndEmail(@Param("userId") String userId,
                                              @Param("email")  String email);

    /** 비밀번호 재설정 토큰 저장 */
    void updateResetToken(@Param("userId")     String userId,
                          @Param("token")      String token,
                          @Param("expiresAt")  java.time.LocalDateTime expiresAt);

    /** 비밀번호 재설정 완료 후 토큰 초기화 */
    void clearResetToken(@Param("userId") String userId);

    /** 토큰으로 유저 조회 (reset_token 일치 + 만료 미경과) */
    Optional<User> selectUserByResetToken(@Param("token") String token);
}