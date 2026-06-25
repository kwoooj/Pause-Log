package com.booklog.domain.library.service;

import com.booklog.domain.book.dao.BookDao;
import com.booklog.domain.book.model.Book;
import com.booklog.domain.library.dao.UserBookDao;
import com.booklog.domain.library.dto.LibraryDto;
import com.booklog.domain.library.model.ReadingStatus;
import com.booklog.domain.library.model.UserBook;
import com.booklog.domain.readingsession.dao.ReadingSessionDao;
import com.booklog.domain.report.event.BookCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LibraryServiceImpl implements LibraryService {

    private final UserBookDao userBookDao;
    private final BookDao bookDao;
    private final ReadingSessionDao readingSessionDao;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public Integer addBookToLibrary(String userId, LibraryDto.AddRequest request) {
        validateAuthenticatedUser(userId);
        if (userBookDao.existsByUserIdAndIsbn(userId, request.getIsbn())) {
            throw new IllegalArgumentException("이미 내 서재에 등록된 도서입니다.");
        }

        bookDao.selectBookByIsbn(request.getIsbn())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다. 먼저 도서를 등록해 주세요."));

        UserBook userBook = UserBook.builder()
                .userId(userId)
                .isbn(request.getIsbn())
                .status(request.getStatus() != null ? request.getStatus() : ReadingStatus.WISH)
                .currentPage(0)
                .build();

        userBookDao.insertUserBook(userBook);
        return userBook.getUserBookId();
    }

    @Override
    public List<LibraryDto.Response> getMyLibrary(String userId, ReadingStatus status, String sort) {
        validateAuthenticatedUser(userId);
        return userBookDao.selectLibraryList(userId, status, sort != null ? sort : "recent");
    }

    @Override
    @Transactional
    public void updateReadingProgress(String userId, Integer userBookId, LibraryDto.UpdateProgressRequest request) {
        validateAuthenticatedUser(userId);
        UserBook userBook = userBookDao.selectUserBookById(userBookId)
                .orElseThrow(() -> new IllegalArgumentException("내 서재에서 해당 도서를 찾을 수 없습니다."));

        if (!userBook.getUserId().equals(userId)) {
            throw new IllegalArgumentException("해당 서재 도서에 대한 수정 권한이 없습니다.");
        }

        Book book = bookDao.selectBookByIsbn(userBook.getIsbn())
                .orElseThrow(() -> new IllegalArgumentException("도서 정보가 존재하지 않습니다."));

        ReadingStatus beforeStatus = userBook.getStatus();

        /*
         * 추가 사항 - customTotalPages 병합 로직
         * PUT /api/v1/library/{userBookId}는 status, currentPage, customTotalPages의 부분 수정을 허용한다.
         * 요청에 없는 값은 기존 userBook 값을 유지하도록 병합한 뒤 updateProgress를 호출한다.
         *
         */
        if (request.getStatus() == null
                && request.getCurrentPage() == null
                && request.getCustomTotalPages() == null
                && request.getRating() == null
                && request.getCustomTitle() == null) {
            throw new IllegalArgumentException("수정할 값이 없습니다.");
        }
         
        Integer nextCurrentPage = request.getCurrentPage() != null
                ? request.getCurrentPage()
                : userBook.getCurrentPage();
         
        Integer nextCustomTotalPages = request.getCustomTotalPages() != null
                ? request.getCustomTotalPages()
                : userBook.getCustomTotalPages();
         
        Integer effectiveTotalPages = nextCustomTotalPages != null
                ? nextCustomTotalPages
                : book.getTotalPages();

        /*
         * [내서재 고도화 6단계 - 완성 코드: 진행 정보 수정 여부 분리]
         * 역할: 별점만 수정하는 요청에서는 현재 페이지 기반 자동 완독 로직을 실행하지 않고,
         * 상태·현재 페이지·전체 페이지 수 수정 요청일 때만 진행 정보 병합을 수행한다.
         */
        boolean hasProgressChange = request.getStatus() != null
                || request.getCurrentPage() != null
                || request.getCustomTotalPages() != null;

        if (hasProgressChange) {
            /*
             * [내서재 고도화 5단계 - 완성 코드: 상태 명시 여부 보존]
             * 역할: status가 요청에 있을 때만 UserBook에 전달해 명시적 상태 변경과 현재 페이지 기반 자동 완독을 구분한다.
             */
            userBook.updateProgress(nextCurrentPage, request.getStatus(), nextCustomTotalPages, effectiveTotalPages);
        }

        /*
         * [내서재 고도화 6단계 - 완성 코드: 별점 부분 수정]
         * 역할: rating만 전달된 요청도 기존 상태와 진행 정보를 유지한 채 사용자별 별점만 갱신한다.
         */
        userBook.updateRating(request.getRating());

        /*
         * [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 부분 수정]
         * 역할: customTitle만 전달된 요청도 기존 상태, 진행 정보, 별점을 유지한 채 표시 제목만 갱신한다.
         */
        userBook.updateCustomTitle(request.getCustomTitle());
         
        userBookDao.updateUserBookProgress(userBook);

        if (beforeStatus != ReadingStatus.COMPLETED && userBook.getStatus() == ReadingStatus.COMPLETED) {
            eventPublisher.publishEvent(new BookCompletedEvent(userId, userBook.getIsbn(), book.getTitle()));
        }
    }

    @Override
    @Transactional
    public void removeBookFromLibrary(String userId, Integer userBookId) {
        validateAuthenticatedUser(userId);
        UserBook userBook = userBookDao.selectUserBookById(userBookId)
                .orElseThrow(() -> new IllegalArgumentException("내 서재에서 해당 도서를 찾을 수 없습니다."));

        if (!userBook.getUserId().equals(userId)) {
            throw new IllegalArgumentException("해당 서재 도서에 대한 삭제 권한이 없습니다.");
        }

        // FK 제약(reading_sessions.user_book_id) 때문에 자식 레코드를 먼저 삭제
        readingSessionDao.deleteByUserBookId(userBookId);
        userBookDao.deleteUserBook(userBookId);
    }

    @Override
    public List<LibraryDto.StatusHistoryResponse> getMyStatusHistory(String userId, int page, int size) {
        validateAuthenticatedUser(userId);
        int offset = (page - 1) * size;
        return userBookDao.selectStatusHistory(userId, offset, size);
    }

    private void validateAuthenticatedUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("인증된 사용자 정보가 없습니다.");
        }
    }
}
