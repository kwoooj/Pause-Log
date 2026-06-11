package com.booklog.domain.community.service;

import java.util.List;

import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.booklog.domain.community.dao.CommunityDao;
import com.booklog.domain.community.dto.AiMatchDto;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.model.PauseLog;
import com.booklog.external.ai.GeminiAiClient;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PauseLogMatchEventListener {

    private final PauseLogDao pauseLogDao;
    private final CommunityDao communityDao;
    private final GeminiAiClient aiClient;
    private final ObjectMapper objectMapper;

    // 매칭 합격 기준점 (예: 유사도 70% 이상)
    private static final double MATCH_THRESHOLD = 0.7;

    /**
     * [비동기 리스너] 퍼즈 로그가 작성되면 백그라운드에서 실행됩니다.
     * @Async("aiMatchExecutor") 를 통해 메인 쓰레드(사용자 응답)를 막지 않습니다.
     */
    @Async("aiMatchExecutor")
    @EventListener
    public void handlePauseLogCreatedEvent(AiMatchDto.PauseLogCreatedEvent event) {
        log.info("🤖 [AI Matcher] 유저 [{}]의 새로운 로그({})에 대한 비동기 매칭을 시작합니다.", event.getUserId(), event.getNewLogId());

        // 1. 같은 책을 읽은 다른 사람들의 공개된 로그(후보군)를 가져옵니다.
        List<PauseLog> candidates = pauseLogDao.selectMatchCandidates(event.getIsbn(), event.getUserId());
        
        if (candidates.isEmpty()) {
            log.info("🤖 [AI Matcher] 비교할 타인의 기록이 없어 매칭을 종료합니다.");
            return;
        }

        // 2. 후보군을 순회하며 AI에게 1:1 유사도 분석을 요청합니다.
        for (PauseLog targetLog : candidates) {
            try {
                String targetContent = targetLog.getQuotedText() + " " + targetLog.getComment();
                
                // AI 프롬프트 호출 (이전에 만든 GeminiAiClient 활용)
                String jsonResponse = aiClient.analyzeSimilarity(event.getFullContent(), targetContent);
                
                // [핵심] JSON 마크다운 백틱 제거 및 정제 로직 추가
                String cleanJson = jsonResponse.replace("```json", "")
                                              .replace("```", "")
                                              .trim();
                
                // JSON 파싱
                AiMatchDto.AiResponse aiResponse = objectMapper.readValue(cleanJson, AiMatchDto.AiResponse.class);

                // 3. 임계점(Threshold) 통과 시 DB에 매칭 결과 Insert
                if (aiResponse.getSimilarityScore() != null && aiResponse.getSimilarityScore() >= MATCH_THRESHOLD) {
                    communityDao.insertMatch(
                            event.getNewLogId(), 
                            targetLog.getLogId(), 
                            aiResponse.getSimilarityScore(), 
                            aiResponse.getMatchedReason()
                    );
                    log.info("🎉 [AI Matcher] 매칭 성공! (Log {} <-> Log {}, Score: {})", event.getNewLogId(), targetLog.getLogId(), aiResponse.getSimilarityScore());
                }

            } catch (Exception e) {
                // 특정 로그 분석 실패 시 전체 프로세스가 죽지 않도록 예외를 잡고 다음 로그로 넘어갑니다.
                log.error("❌ [AI Matcher] Log ID {} 와의 매칭 분석 중 오류 발생: {}", targetLog.getLogId(), e.getMessage());
            }
        }
        log.info("🤖 [AI Matcher] 비동기 매칭 작업이 모두 완료되었습니다.");
    }
}