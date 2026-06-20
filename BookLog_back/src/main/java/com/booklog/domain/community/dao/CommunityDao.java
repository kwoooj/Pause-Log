package com.booklog.domain.community.dao;

import com.booklog.domain.community.dto.CommunityDto;
import com.booklog.domain.community.model.CommunityModels;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Optional;

@Mapper
public interface CommunityDao {

    // --- Comment (댓글) ---
    void insertComment(CommunityModels.Comment comment);
    List<CommunityDto.CommentResponse> selectCommentsByLogId(Integer logId);
    Optional<CommunityModels.Comment> selectCommentById(Integer commentId);
    void deleteComment(Integer commentId); // Soft Delete
    // 단건 조회
    Optional<CommunityDto.CommentResponse> selectCommentResponseById(Integer commentId);

    // --- Like (좋아요) ---
    int checkLikeExists(@Param("logId") Integer logId, @Param("userId") String userId);
    void insertLike(@Param("logId") Integer logId, @Param("userId") String userId);
    void deleteLike(@Param("logId") Integer logId, @Param("userId") String userId);
    int countLikesByLogId(Integer logId);

    /*
     * 역할: 최근 7일 동안 받은 좋아요 수 기준 Top 5 문장을 전용 응답 DTO로 조회한다.
     */
    List<CommunityDto.WeeklyQuoteResponse> selectWeeklyQuotes();

    // --- Match (자카드 유사도 기반 매칭) ---
    List<CommunityDto.MatchResponse> selectMatchesByLogId(Integer logId);
    
    
    /*
     * insertMatch 선언에서 reason 파라미터를 제거하고 다음 선언으로 교체한다.
     */
    void insertMatch(
            @Param("logId1") Integer logId1,
            @Param("logId2") Integer logId2,
            @Param("score") Double score
    );
}
