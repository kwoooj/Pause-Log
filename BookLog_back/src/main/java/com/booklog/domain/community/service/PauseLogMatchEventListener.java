package com.booklog.domain.community.service;


import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.booklog.domain.pauselog.event.PauseLogCreatedEvent;
import com.booklog.domain.pauselog.event.PauseLogUpdatedEvent;

import lombok.RequiredArgsConstructor;

/*
 * [오류 교정 6번 - 공통 갱신 서비스 의존성 적용 예정 위치]
 * 역할: 이 리스너에서 직접 수행 중인 조회·계산·저장을
 * PauseLogMatchRefreshService로 분리한 뒤 생성/수정 이벤트가 함께 재사용한다.

     * [오류 교정 6번 - 클래스 마지막에 수정 이벤트 리스너 추가 예정]
     * 역할: 인용구 또는 페이지 수정이 저장된 뒤 같은 트랜잭션에서 매칭을 재계산한다.
     * 실패하면 로그 수정과 매칭 변경이 함께 롤백되어 서로 다른 상태가 남지 않는다.
  
     * 주의:
     * 기존 생성 이벤트 본문과 공통 서비스 호출을 동시에 실행하면 중복 계산된다.
     * 생성은 비동기 AFTER_COMMIT, 수정은 동기 BEFORE_COMMIT으로 섞을 경우
     * 생성 직후 수정 시 과거 계산이 최신 결과를 덮을 수 있으므로,
     * 실제 전환 시 두 이벤트를 동기 BEFORE_COMMIT으로 통일하는 것을 우선 검토한다.
     */


@Component
@RequiredArgsConstructor
public class PauseLogMatchEventListener {

    private final PauseLogMatchRefreshService matchRefreshService;

    /**
     * [역할]
     * 로그 생성 트랜잭션이 커밋되기 전에 최초 매칭을 계산한다.
     * 수정 이벤트와 동일한 동기 정책을 사용하여 생성 직후 수정 요청과
     * 기존 비동기 계산이 서로 덮어쓰는 경쟁 상태를 방지한다.
     */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void handlePauseLogCreatedEvent(PauseLogCreatedEvent event) {
        matchRefreshService.refresh(event.logId());
    }

    /**
     * [역할]
     * 인용구 또는 페이지 수정이 저장된 뒤 같은 트랜잭션에서 매칭을 재계산한다.
     * 실패 시 로그 수정과 매칭 변경을 함께 롤백한다.
     */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void handlePauseLogUpdatedEvent(PauseLogUpdatedEvent event) {
        matchRefreshService.refresh(event.logId());
    }
}






// 기존 코드

//import java.util.List;
//
//import org.springframework.scheduling.annotation.Async;
//import org.springframework.stereotype.Component;
//
//import com.booklog.domain.community.dao.CommunityDao;
//import com.booklog.domain.community.similarity.QuoteSimilarityResult;
//import com.booklog.domain.pauselog.dao.PauseLogDao;
//import com.booklog.domain.pauselog.event.PauseLogCreatedEvent;
//import com.booklog.domain.pauselog.model.PauseLog;
//
//import org.springframework.transaction.event.TransactionPhase;
//import org.springframework.transaction.event.TransactionalEventListener;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//
//@Slf4j
//@Component
//@RequiredArgsConstructor
//public class PauseLogMatchEventListener {
//
//    // 유사도 임계값과 계산 책임은 QuoteSimilarityService가 관리한다.
//    private final PauseLogDao pauseLogDao;
//    private final CommunityDao communityDao;
//    private final QuoteSimilarityService quoteSimilarityService;
//
//    /**
//     * [비동기 리스너] 퍼즈 로그가 작성되면 백그라운드에서 실행됩니다.
//     * @Async("logMatchExecutor") 를 통해 메인 쓰레드(사용자 응답)를 막지 않습니다.
//     */
//    // 로그 생성 트랜잭션이 커밋된 후 기준 로그를 조회하고 비동기 매칭을 수행한다.
//    @Async("logMatchExecutor")
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void handlePauseLogCreatedEvent(PauseLogCreatedEvent event) {
//        log.info("[QuoteMatcher] matching started. logId={}", event.logId());
//
//        PauseLog sourceLog = pauseLogDao.selectLogById(event.logId())
//                .orElse(null);
//
//        if (sourceLog == null) {
//            log.warn("[QuoteMatcher] source log not found. logId={}",
//                    event.logId());
//            return;
//        }
//
//        if (sourceLog.getPageNum() == null) {
//            log.warn("[QuoteMatcher] source page is missing. logId={}",
//                    sourceLog.getLogId());
//            return;
//        }
//
//        int startPage = Math.max(1, sourceLog.getPageNum() - 1);
//        int endPage = sourceLog.getPageNum() + 1;
//
//        List<PauseLog> candidates = pauseLogDao.selectMatchCandidates(
//                sourceLog.getIsbn(),
//                sourceLog.getUserId(),
//                startPage,
//                endPage
//        );
//
//        if (candidates.isEmpty()) {
//            log.info("[QuoteMatcher] no candidates. logId={}, range={}~{}",
//                    sourceLog.getLogId(), startPage, endPage);
//            return;
//        }
//
//        List<QuoteSimilarityResult> matches =
//                quoteSimilarityService.findSimilarQuotes(sourceLog, candidates);
//
//        if (matches.isEmpty()) {
//            log.info("[QuoteMatcher] no similar quotes. logId={}",
//                    sourceLog.getLogId());
//            return;
//        }
//
//        for (QuoteSimilarityResult match : matches) {
//            try {
//                communityDao.insertMatch(
//                        sourceLog.getLogId(),
//                        match.getTargetLogId(),
//                        match.getSimilarityScore()
//                );
//
//                log.info("[QuoteMatcher] match saved. source={}, target={}, score={}",
//                        sourceLog.getLogId(),
//                        match.getTargetLogId(),
//                        match.getSimilarityScore());
//            } catch (Exception e) {
//                log.error("[QuoteMatcher] failed to save match. source={}, target={}",
//                        sourceLog.getLogId(),
//                        match.getTargetLogId(),
//                        e);
//            }
//        }
//    }
//}


