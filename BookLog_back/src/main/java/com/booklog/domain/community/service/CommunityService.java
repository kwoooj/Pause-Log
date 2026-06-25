package com.booklog.domain.community.service;

import java.util.List;

import com.booklog.domain.community.dto.CommunityDto;

public interface CommunityService {
	CommunityDto.CommentResponse addComment(Integer logId, String userId, CommunityDto.CommentRequest request);
	/*
	 * [작업 실행 순서 6.4 - 완성 코드: 댓글 수정 서비스 계약]
	 * 역할: 컨트롤러가 댓글 수정 요청을 서비스 계층으로 위임할 수 있도록 계약을 추가한다.
	 * 기능: 댓글 ID, 요청 사용자 ID, 수정 요청 본문을 받아 수정된 CommentResponse를 반환한다.
	 */
	CommunityDto.CommentResponse updateComment(Integer commentId, String userId, CommunityDto.CommentRequest request);
	
	void deleteComment(Integer commentId, String userId);
	CommunityDto.LikeResponse toggleLike(Integer logId, String userId);
	/*
	 * 역할: 구현체가 요청 사용자와 로그 소유자를 비교할 수 있도록 userId를 전달한다.
	 */
	List<CommunityDto.MatchResponse> getMatchedLogs(Integer logId, String userId);

	List<CommunityDto.MatchResponse> refreshMatchedLogs(Integer logId, String userId);

	List<CommunityDto.CommentResponse> getComments(Integer logId);

	/*
	 * 역할: 홈 API가 최근 7일 좋아요 Top 5 문장 목록을 조회할 수 있도록 계약을 제공한다.
	 */
	List<CommunityDto.WeeklyQuoteResponse> getWeeklyQuotes();

	List<CommunityDto.MyCommentResponse> getMyComments(String userId, int page, int size);
	List<CommunityDto.MyLikeResponse> getMyLikes(String userId, int page, int size);
}
