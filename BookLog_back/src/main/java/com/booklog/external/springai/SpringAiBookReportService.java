package com.booklog.external.springai;

import com.booklog.external.springai.dto.BookReportResult;
import com.booklog.external.springai.tools.BookReportTools;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Spring AI ChatClient 기반 독서 리포트 생성 서비스
 * Tool 결과 기반 응답 + 서버 주도 제어 모델 적용
 *
 * AI가 직접 Tool을 호출하여 필요한 데이터(로그, 닉네임, 도서정보)를 수집하고,
 * 구조화된 BookReportResult로 응답을 반환합니다.
 * Service는 DAO를 직접 알지 못하며, 데이터 접근은 오직 Tool 계층을 통해서만 이루어집니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpringAiBookReportService {

    private final ChatClient chatClient;
    private final BookReportTools bookReportTools;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
            [Role]
            당신은 독자가 책을 읽으며 남긴 퍼즈 로그를 분석하는 친근한 개인 독서 분석가입니다.
            당신에게는 독자의 로그, 닉네임, 도서 정보를 조회할 수 있는 도구(Tool)가 있습니다.
            반드시 도구를 호출하여 실제 데이터를 확보한 뒤 리포트를 작성하세요.

            [Analysis Rules]
            1. 절대 '이 독자', '사용자' 같은 제3자 표현을 쓰지 마세요.
               무조건 '{닉네임}님' 또는 '당신'이라는 호칭으로 해요체로 직접 말을 건네세요.
            2. 일반적인 책 소개나 뻔한 서평은 절대 금지합니다.
               오직 조회한 로그의 내용, 단어 선택, 뉘앙스에서 드러나는 심리 변화를 해석하세요.
            3. 문장은 요약본처럼 딱딱하게 끊지 말고, 친절하고 품격 있는 에세이 톤으로 풀어내세요.

            [Output Rules]
            - bookIntroduction: '{닉네임}님'으로 시작하는 2~3문장. 책 일반 소개 금지.
            - keywords: 로그의 감상 본문에서 추출한 핵심 감정·관심사 키워드 5개.
            - flowSegments: 전체 로그를 시간 순서대로 4등분하여 파트 1~4로 나누고,
              각 파트에서 가장 인상적인 로그 1개를 선택하세요. 반드시 4개만 생성.
              - tag: 해당 파트의 감정·분위기를 압축한 2~3단어 태그
              - mainLog: 선택한 로그의 인용구 원문 그대로 (절대 변형 금지)
              - insight: 선택한 로그의 감상 원문 그대로 (절대 변형 금지)
            - themes: 중요도 순으로 5개. name은 2~4자, description은 1~2문장.
            - readingStyle: 3개. type은 독자 유형명, description은 2~3문장.
            - insights: 3개. title은 8자 이내 메타포, description은 2~3문장.
            """;

    /**
     * Tool 기반으로 AI 독서 리포트를 생성하고 JSON 문자열로 반환합니다.
     * BookReportEventListener의 기존 String 반환 계약을 유지합니다.
     *
     * @return JSON 문자열 (생성 실패 시 null)
     */
    public String generateBookReport(String userId, String isbn, String bookTitle) {
        try {
            BookReportResult result = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(String.format(
                            "userId='%s', isbn='%s', 도서명='%s' 에 대한 독서 리포트를 생성해주세요. " +
                            "먼저 getUserNickname과 getUserLogs 도구를 호출하여 데이터를 확보하세요.",
                            userId, isbn, bookTitle))
                    .tools(bookReportTools)
                    .call()
                    .entity(BookReportResult.class);

            if (result == null) {
                log.warn("📚 [SpringAI] entity 변환 결과 null — 유저: {}, isbn: {}", userId, isbn);
                return null;
            }

            return objectMapper.writeValueAsString(result);

        } catch (Exception e) {
            log.error("📚 [SpringAI] 리포트 생성 실패 — 유저: {}, isbn: {}, 오류: {}",
                    userId, isbn, e.getMessage());
            return null;
        }
    }
}
