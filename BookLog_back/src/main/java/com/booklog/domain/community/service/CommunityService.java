package com.booklog.domain.community.service;

import java.util.List;

import com.booklog.domain.community.dto.CommunityDto;

public interface CommunityService {
	CommunityDto.CommentResponse addComment(Integer logId, String userId, CommunityDto.CommentRequest request);
	void deleteComment(Integer commentId, String userId);
	CommunityDto.LikeResponse toggleLike(Integer logId, String userId);
	List<CommunityDto.MatchResponse> getMatchedLogs(Integer logId);
	List<CommunityDto.CommentResponse> getComments(Integer logId);
}
