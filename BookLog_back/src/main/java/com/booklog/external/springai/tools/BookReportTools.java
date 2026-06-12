package com.booklog.external.springai.tools;

import com.booklog.domain.book.dao.BookDao;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.user.dao.UserDao;
import com.booklog.domain.user.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Spring AI Tool 계층
 * AI가 리포트 생성 중 필요한 데이터를 직접 요청(function call)할 수 있도록 도구를 제공합니다.
 * DAO는 오직 이 계층에서만 호출되며, Service는 DAO를 직접 알지 못합니다.
 */
@Component
@RequiredArgsConstructor
public class BookReportTools {

    private final PauseLogDao pauseLogDao;
    private final UserDao userDao;
    private final BookDao bookDao;

    @Tool(description = """
            특정 유저(userId)가 특정 도서(isbn)에 작성한 퍼즈 로그 목록을 조회합니다.
            각 로그는 날짜(logDate), 페이지(pageNum), 인용구(quotedText), 감상(comment)을 포함합니다.
            반드시 이 도구를 먼저 호출하여 실제 독서 기록을 확보한 뒤 리포트를 생성하세요.
            """)
    public List<PauseLogDto.Response> getUserLogs(String userId, String isbn) {
        return pauseLogDao.selectLogsByUserAndIsbn(userId, isbn);
    }

    @Tool(description = """
            유저 ID(userId)로 해당 유저의 닉네임을 조회합니다.
            리포트 본문에서 독자를 호칭할 때 사용합니다. 닉네임이 없으면 '독자'를 반환합니다.
            """)
    public String getUserNickname(String userId) {
        return userDao.selectUserById(userId)
                .map(User::getNickname)
                .filter(n -> n != null && !n.isBlank())
                .orElse("독자");
    }

    @Tool(description = """
            ISBN으로 도서의 제목(title)과 저자(author)를 조회합니다.
            리포트 문맥에서 도서명을 정확히 언급해야 할 때 사용하세요.
            """)
    public String getBookInfo(String isbn) {
        return bookDao.selectBookByIsbn(isbn)
                .map(b -> "제목: " + b.getTitle() + " / 저자: " + b.getAuthor())
                .orElse("도서 정보 없음");
    }
}
