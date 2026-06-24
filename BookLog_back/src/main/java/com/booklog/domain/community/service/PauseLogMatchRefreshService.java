/*
 * [오류 교정 6번 - 공통 매칭 갱신 서비스 자리표시자]
 *
 * 현재 파일은 주석만 포함하며 Spring Bean이나 실행 코드를 생성하지 않는다.
 *
 * 역할:
 * 생성 이벤트와 수정 이벤트가 같은 매칭 처리 절차를 재사용하도록
 * 기존 매칭 삭제, 최신 로그 조회, 후보 조회, 포함 유사도 계산, 새 매칭 저장을 전담한다.
 */
package com.booklog.domain.community.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.booklog.domain.community.dao.CommunityDao;
import com.booklog.domain.community.similarity.QuoteSimilarityResult;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.model.PauseLog;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PauseLogMatchRefreshService {
    private final PauseLogDao pauseLogDao;
    private final CommunityDao communityDao;
    private final QuoteSimilarityService quoteSimilarityService;
 
    @Transactional(propagation = Propagation.REQUIRED)
    public void refresh(Integer logId) {
        PauseLog sourceLog = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 로그입니다."));

        // 과거 인용구 기준 매칭을 먼저 제거한다.
        communityDao.deleteMatchesByLogId(logId);
        if (sourceLog.getPageNum() == null) return;

        int startPage = Math.max(1, sourceLog.getPageNum() - 1);
        int endPage = sourceLog.getPageNum() + 1;
        List<PauseLog> candidates = pauseLogDao.selectMatchCandidates(
                sourceLog.getIsbn(), sourceLog.getUserId(), startPage, endPage);

        List<QuoteSimilarityResult> matches =
                quoteSimilarityService.findSimilarQuotes(sourceLog, candidates);
        for (QuoteSimilarityResult match : matches) {
            communityDao.insertMatch(
                    sourceLog.getLogId(),
                    match.getTargetLogId(),
                    match.getSimilarityScore());
        }
    }
}
