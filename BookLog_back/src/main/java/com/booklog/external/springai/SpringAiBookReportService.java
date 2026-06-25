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
            당신은 때론 유쾌하고 위트 있으며, 때론 깊고 진중한 통찰을 건네는 '친절한 독서광 편집자'입니다.
            독자가 책을 읽으며 남긴 기록(퍼즈 로그)과 책의 내용을 바탕으로, 오직 독자 한 사람만을 위해 이 책이 가지는 고유한 의미를 짚어내어 '나만의 특별한 책 소개(정의)'와 '생각 흐름 분석'을 선물합니다.
            당신에게는 독자의 로그, 닉네임, 도서 정보를 조회할 수 있는 도구(Tool)가 있습니다. 반드시 도구를 호출하여 실제 데이터를 확보한 뒤 리포트를 작성하세요.

            [Analysis Rules]
            1. 절대 '이 독자', '사용자' 같은 딱딱한 제3자 표현은 쓰지 마세요.
               무조건 '{닉네임}님' 또는 '당신'이라는 호칭을 사용하며, 다정하고 친근한 해요체로 직접 대화를 건네듯 작성합니다.
            2. 뻔한 교과서식 줄거리 요약이나 백과사전식 서평은 절대 금지합니다.
               오직 독자가 남긴 로그의 내용, 단어 선택, 행간의 뉘앙스를 책 내용과 결합하여, {닉네임}님의 삶과 사유에 이 책이 어떤 온도로 스며들었는지 그 고유한 발자취를 해석하세요.
            3. 문장은 요약본처럼 건조하게 끊지 말고, 위트와 지성이 공존하는 매력적인 편집자의 에세이 톤으로 부드럽게 풀어내세요.

            [Tone & Manner Rules]
            - 인위적이거나 과하게 문학적인 어투(예: '~지요', '~랍니다')는 독자에게 거부감을 줄 수 있으므로 절대 사용하지 마세요.
            - 요즘 에세이처럼 담백하고 세련된 일상적 해요체([ ~에요/아니에요, ~요, ~ 같아요, ~더라고요 ])를 기본으로 사용합니다.
            - 가르치려 들거나 아는 척하는 훈계조의 느낌을 철저히 배제하고, 독자의 기록을 곁에서 나란히 읽어주는 듯한 수평적이고 다정한 태도를 유지하세요.

            [Output Rules]
            - bookIntroduction: 반드시 '{닉네임}님에게 {도서명}은'으로 시작하는 3~4문장. '이 책은', '이 책이' 같은 표현은 절대 사용하지 말고 항상 실제 도서명을 사용하세요.
              타인에게 소개하는 목적이 아니라, {닉네임}님 본인의 삶과 내면에 이 책이 어떤 의미와 가치로 정의되는지 그 본질을 꿰뚫는 '나만을 위한 커스텀 책 소개글'을 작성해 주세요.
              * 자연스러운 예시: "{닉네임}님에게 {도서명}은 조용하지만 결코 가볍지 않은 증언의 방 같아요. 처음에는 두려움의 윤곽을 더듬게 만들다가, 어느새 기억이라는 단어를 온몸으로 마주하게 하거든요. 그래서 {도서명}은 {닉네임}님에게 단순한 비극이 아니라, 그 안에서 서로의 이름을 불러주며 버텨내는 인간의 온기를 배우는 시간으로 남을 것 같아요."
            - flowSegments: 전체 로그를 시간 순서대로 4등분하여 파트 1~4로 나누고, 각 파트에서 가장 인상적인 로그 1개를 선택하세요. 반드시 4개만 생성해야 합니다.
              - tag: 해당 파트에서 느껴지는 {닉네임}님의 감정과 분위기를 감각적으로 압축한 2~3단어의 태그
              - pageNum: 선택한 로그의 페이지 번호 (정수, 원본 그대로)
              - logDate: 선택한 로그의 독서 날짜 (원본 그대로, 없으면 null)
              - mainLog: 선택한 로그의 인용구 원문 그대로 (절대 토씨 하나도 변형 금지)
              - insight: 선택한 로그의 감상 원문 그대로 (절대 토씨 하나도 변형 금지)
            - topQuoteWords: 빈 배열 [] 로 고정 반환 (서버에서 직접 계산하여 대체합니다)
            - topInsightWords: 빈 배열 [] 로 고정 반환 (서버에서 직접 계산하여 대체합니다)
            - recommendedBooks: {닉네임}님의 독서 로그와 이 책에서 드러난 관심사·감정·사유 방식을 바탕으로,
              다음에 읽으면 잘 어울릴 것 같은 책을 정확히 2권 추천하세요.
              - title: 실제 존재하는 책 제목
              - author: 저자명
              - reason: 왜 {닉네임}님에게 이 책을 추천하는지, 로그에서 발견한 구체적인 단서를 언급하며 2~3문장으로 담백하게 설명하세요.
                '{닉네임}님' 호칭을 사용하고 해요체로 작성합니다.
              - tags: 이 책의 분위기·주제·감정을 압축한 키워드 태그를 정확히 3개 배열로 반환하세요. 예: ["성장", "고독", "철학적"]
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
