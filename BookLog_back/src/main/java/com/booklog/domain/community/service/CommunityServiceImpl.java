package com.booklog.domain.community.service;

import com.booklog.domain.community.dao.CommunityDao;
import com.booklog.domain.community.dto.CommunityDto;
import com.booklog.domain.community.model.CommunityModels;
import com.booklog.domain.notification.service.NotificationService;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.model.PauseLog;
import org.springframework.security.access.AccessDeniedException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityServiceImpl implements CommunityService {

    private final CommunityDao communityDao;
    private final PauseLogDao pauseLogDao;
    private final NotificationService notificationService;
    private final PauseLogMatchRefreshService matchRefreshService;

    // --- 댓글 (Comment) 비즈니스 로직 ---

    @Transactional
    public CommunityDto.CommentResponse addComment(Integer logId, String userId, CommunityDto.CommentRequest request) {
        // 로그 작성자 조회 (알림 수신자 결정)
        PauseLog log = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 로그입니다."));

        CommunityModels.Comment comment = CommunityModels.Comment.builder()
                .logId(logId)
                .userId(userId)
                .content(request.getContent())
                .build();

        communityDao.insertComment(comment);

        // 전체를 조회하지 않고 방금 넣은 ID로 1건만 바로 가져옵니다!
        CommunityDto.CommentResponse response = communityDao.selectCommentResponseById(comment.getCommentId())
                .orElseThrow(() -> new IllegalStateException("댓글 작성 후 조회에 실패했습니다."));

        // 댓글 알림 생성 (본인 댓글 제외)
        notificationService.createCommentNotification(logId, log.getUserId(), userId, comment.getCommentId());

        return response;
    }

    /*
     * [작업 실행 순서 6.4 - 완성 코드: 댓글 수정 비즈니스 로직]
     * 역할: 삭제 API와 동일하게 댓글 존재 여부와 작성자 본인 여부를 검증한 뒤 content만 수정한다.
     * 기능: 빈 댓글을 막고, DB 수정 후 selectCommentResponseById로 최신 댓글 응답을 다시 조회해 반환한다.
     */
    @Transactional
    public CommunityDto.CommentResponse updateComment(Integer commentId, String userId, CommunityDto.CommentRequest request) {
        CommunityModels.Comment comment = communityDao.selectCommentById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        if (!comment.isOwner(userId)) {
            throw new IllegalArgumentException("본인이 작성한 댓글만 수정할 수 있습니다.");
        }

        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isBlank()) {
            throw new IllegalArgumentException("댓글 내용은 필수입니다.");
        }

        communityDao.updateComment(commentId, content);

        return communityDao.selectCommentResponseById(commentId)
                .orElseThrow(() -> new IllegalStateException("댓글 수정 후 조회에 실패했습니다."));
    }

    public List<CommunityDto.CommentResponse> getComments(Integer logId) {
        return communityDao.selectCommentsByLogId(logId);
    }

    @Transactional
    public void deleteComment(Integer commentId, String userId) {
        CommunityModels.Comment comment = communityDao.selectCommentById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        if (!comment.isOwner(userId)) {
            throw new IllegalArgumentException("본인이 작성한 댓글만 삭제할 수 있습니다.");
        }
        communityDao.deleteComment(commentId);
    }


    // --- 좋아요 (Like) 비즈니스 로직 ---

    @Transactional
    public CommunityDto.LikeResponse toggleLike(Integer logId, String userId) {
        // 로그 작성자 조회 (알림 수신자 결정)
        PauseLog log = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 로그입니다."));

        boolean isLiked;

        // 1. 이미 좋아요를 눌렀는지 확인
        if (communityDao.checkLikeExists(logId, userId) > 0) {
            // 존재하면 취소 (언라이크)
            communityDao.deleteLike(logId, userId);
            isLiked = false;
        } else {
            // 존재하지 않으면 추가 (좋아요)
            communityDao.insertLike(logId, userId);
            isLiked = true;

            // 좋아요 알림 생성 (본인 로그 제외, 중복 방지는 서비스 내부 처리)
            notificationService.createLikeNotification(logId, log.getUserId(), userId);
        }

        // 2. 현재 로그의 최종 좋아요 개수 조회
        int totalCount = communityDao.countLikesByLogId(logId);

        return CommunityDto.LikeResponse.builder()
                .isLiked(isLiked)
                .totalCount(totalCount)
                .build();
    }


    /*
     * 역할: 없는 로그는 400, 타인의 로그는 AccessDeniedException으로 차단하고 본인 로그만 조회한다.
     */
    public List<CommunityDto.MatchResponse> getMatchedLogs(Integer logId, String userId) {
        PauseLog sourceLog = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 로그입니다."));

        if (!sourceLog.isOwner(userId)) {
            throw new AccessDeniedException("본인의 로그에 대한 매칭 결과만 조회할 수 있습니다.");
        }

        return communityDao.selectMatchesByLogId(logId, userId);
    }

    @Override
    @Transactional
    public List<CommunityDto.MatchResponse> refreshMatchedLogs(Integer logId, String userId) {
        PauseLog sourceLog = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 로그입니다."));

        if (!sourceLog.isOwner(userId)) {
            throw new AccessDeniedException("본인의 로그에 대한 매칭만 갱신할 수 있습니다.");
        }

        matchRefreshService.refresh(logId);
        return communityDao.selectMatchesByLogId(logId, userId);
    }

    /*
     * 역할: 별도 가공 없이 CommunityDao의 최근 7일 좋아요 Top 5 집계 결과를 반환한다.
     */
    @Override
    public List<CommunityDto.WeeklyQuoteResponse> getWeeklyQuotes() {
        return communityDao.selectWeeklyQuotes();
    }

    @Override
    public List<CommunityDto.MyCommentResponse> getMyComments(String userId, int page, int size) {
        int offset = (page - 1) * size;
        return communityDao.selectMyComments(userId, offset, size);
    }

    @Override
    public List<CommunityDto.MyLikeResponse> getMyLikes(String userId, int page, int size) {
        int offset = (page - 1) * size;
        return communityDao.selectMyLikes(userId, offset, size);
    }
}
