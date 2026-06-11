package com.booklog.domain.user.dao;

import com.booklog.domain.user.model.RefreshToken;
import org.apache.ibatis.annotations.Mapper;
import java.util.Optional;

@Mapper
public interface RefreshTokenDao {
    void insert(RefreshToken token);
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void revokeByTokenHash(String tokenHash);
    void revokeAllByUserId(String userId);
}
