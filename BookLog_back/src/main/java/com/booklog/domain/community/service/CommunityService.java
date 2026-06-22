package com.booklog.domain.community.service;

import java.util.List;

import com.booklog.domain.community.dto.CommunityDto;

public interface CommunityService {
	CommunityDto.CommentResponse addComment(Integer logId, String userId, CommunityDto.CommentRequest request);
	void deleteComment(Integer commentId, String userId);
	CommunityDto.LikeResponse toggleLike(Integer logId, String userId);
	/*
	 * 역할: 구현체가 요청 사용자와 로그 소유자를 비교할 수 있도록 userId를 전달한다.
	 */
	List<CommunityDto.MatchResponse> getMatchedLogs(Integer logId, String userId);

	List<CommunityDto.CommentResponse> getComments(Integer logId);

	/*
	 * 역할: 홈 API가 최근 7일 좋아요 Top 5 문장 목록을 조회할 수 있도록 계약을 제공한다.
	 */
	List<CommunityDto.WeeklyQuoteResponse> getWeeklyQuotes();
}
