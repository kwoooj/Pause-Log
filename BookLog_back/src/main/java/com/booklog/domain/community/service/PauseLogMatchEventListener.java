package com.booklog.domain.community.service;

import java.util.List;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.booklog.domain.community.dao.CommunityDao;
import com.booklog.domain.community.similarity.QuoteSimilarityResult;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.event.PauseLogCreatedEvent;
import com.booklog.domain.pauselog.model.PauseLog;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PauseLogMatchEventListener {

    // 유사도 임계값과 계산 책임은 QuoteSimilarityService가 관리한다.
    private final PauseLogDao pauseLogDao;
    private final CommunityDao communityDao;
    private final QuoteSimilarityService quoteSimilarityService;

    /**
     * [비동기 리스너] 퍼즈 로그가 작성되면 백그라운드에서 실행됩니다.
     * @Async("logMatchExecutor") 를 통해 메인 쓰레드(사용자 응답)를 막지 않습니다.
     */
    // 로그 생성 트랜잭션이 커밋된 후 기준 로그를 조회하고 비동기 매칭을 수행한다.
    @Async("logMatchExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePauseLogCreatedEvent(PauseLogCreatedEvent event) {
        log.info("[QuoteMatcher] matching started. logId={}", event.logId());

        PauseLog sourceLog = pauseLogDao.selectLogById(event.logId())
                .orElse(null);

        if (sourceLog == null) {
            log.warn("[QuoteMatcher] source log not found. logId={}",
                    event.logId());
            return;
        }

        if (sourceLog.getPageNum() == null) {
            log.warn("[QuoteMatcher] source page is missing. logId={}",
                    sourceLog.getLogId());
            return;
        }

        int startPage = Math.max(1, sourceLog.getPageNum() - 1);
        int endPage = sourceLog.getPageNum() + 1;

        List<PauseLog> candidates = pauseLogDao.selectMatchCandidates(
                sourceLog.getIsbn(),
                sourceLog.getUserId(),
                startPage,
                endPage
        );

        if (candidates.isEmpty()) {
            log.info("[QuoteMatcher] no candidates. logId={}, range={}~{}",
                    sourceLog.getLogId(), startPage, endPage);
            return;
        }

        List<QuoteSimilarityResult> matches =
                quoteSimilarityService.findSimilarQuotes(sourceLog, candidates);

        if (matches.isEmpty()) {
            log.info("[QuoteMatcher] no similar quotes. logId={}",
                    sourceLog.getLogId());
            return;
        }

        for (QuoteSimilarityResult match : matches) {
            try {
                communityDao.insertMatch(
                        sourceLog.getLogId(),
                        match.getTargetLogId(),
                        match.getSimilarityScore()
                );

                log.info("[QuoteMatcher] match saved. source={}, target={}, score={}",
                        sourceLog.getLogId(),
                        match.getTargetLogId(),
                        match.getSimilarityScore());
            } catch (Exception e) {
                log.error("[QuoteMatcher] failed to save match. source={}, target={}",
                        sourceLog.getLogId(),
                        match.getTargetLogId(),
                        e);
            }
        }
    }
}
