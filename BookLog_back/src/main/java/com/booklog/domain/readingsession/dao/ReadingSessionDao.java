package com.booklog.domain.readingsession.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.booklog.domain.readingsession.dto.ReadingSessionDto;
import com.booklog.domain.readingsession.model.ReadingSession;

@Mapper
public interface ReadingSessionDao {

    /** 읽기 세션 저장 */
    void insert(ReadingSession session);

    /** 특정 사용자의 읽기 세션 목록 조회 (최신순) */
    List<ReadingSessionDto.Response> selectByUserId(
            @Param("userId") String userId,
            @Param("size") int size);

    /** 내 서재 도서 삭제 전 연관 세션 일괄 삭제 */
    void deleteByUserBookId(@Param("userBookId") Integer userBookId);
}
