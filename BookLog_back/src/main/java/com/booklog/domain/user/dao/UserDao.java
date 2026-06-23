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
    
    // 회원 정보 수정 (Update)
    void updateUser(User user);
    
    // 비밀번호 단독 업데이트
    void updatePassword(@Param("userId") String userId, @Param("password") String password);

    // 프로필 이미지 URL 단독 업데이트
    void updateProfileImage(@Param("userId") String userId, @Param("profileImage") String profileImage);

    // 회원 탈퇴 (Soft Delete - Update is_deleted = true)
    void deleteUser(String userId);
}