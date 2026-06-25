package com.booklog.domain.book.service;

import com.booklog.domain.book.dao.BookDao;
import com.booklog.domain.book.dto.BookDto;
import com.booklog.domain.book.model.Book;
import com.booklog.external.aladin.AladinApiClient;
import com.booklog.external.naver.NaverApiClient;
import com.booklog.external.springai.SpringAiBookSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookServiceImpl implements BookService {

    private final BookDao bookDao;
    private final AladinApiClient aladinApiClient;
    private final NaverApiClient naverApiClient;
    private final SpringAiBookSummaryService bookSummaryService;

    /**
     * 1. 외부 도서 검색 - 네이버 책 검색 API 사용 (이미지 출처: 네이버)
     * queryType은 알라딘 전용 파라미터이므로 네이버 검색에서는 무시된다.
     */
    public BookDto.SearchResult searchBooks(String keyword, int start, String queryType) {
        return naverApiClient.searchBooks(keyword, start);
    }

    /**
     * [Read] DB 내부 도서 검색 (ISBN이 아닌 제목/저자 기반 유저 친화적 검색)
     */
    public List<BookDto.Response> searchLocalBooks(String keyword) {
        return bookDao.searchBooksByKeyword(keyword).stream()
                .map(BookDto.Response::fromEntity)
                .toList();
    }

    /*
     * 역할: 별도 가공 없이 BookDao의 최근 7일 Top 5 집계 결과를 반환한다.
     */
    @Override
    public List<BookDto.PopularResponse> getPopularBooks() {
        return bookDao.selectPopularBooks();
    }

    /**
     * 2. 도서 단건 상세 조회 (스마트 폴백 적용)
     * - 1순위: 우리 DB(books)에서 조회
     *          shortSummary가 없는 기존 도서는 on-demand로 AI 생성 후 업데이트한다.
     * - 2순위: DB에 없으면 알라딘 API에서 단건 조회 후 우리 DB에 영구 적재(On-Demand)
     *          이때 표지 이미지는 네이버 API에서 가져온 URL로 교체한다.
     */
    @Transactional
    public BookDto.Response getBookDetail(String isbn) {
        return bookDao.selectBookByIsbn(isbn)
                .map(BookDto.Response::fromEntity)
                .orElseGet(() -> fetchFromApiAndSave(isbn));
    }

    @Override
    @Transactional
    public BookDto.Response generateBookSummary(String isbn) {
        Book book = bookDao.selectBookByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다."));

        if (hasText(book.getDescription()) && hasText(book.getKeyword())) {
            return BookDto.Response.fromEntity(book);
        }

        String rawDescription = book.getDescription();
        try {
            BookDto.RegisterRequest apiData = aladinApiClient.searchByIsbn(isbn);
            if (apiData != null && hasText(apiData.getDescription())) {
                rawDescription = apiData.getDescription();
            }
        } catch (Exception e) {
            log.warn("AI 소개 생성을 위한 원문 소개 조회 실패 (isbn={}): {}", isbn, e.getMessage());
        }

        SpringAiBookSummaryService.BookSummaryResult summary =
                bookSummaryService.generateDescriptionAndKeyword(book.getTitle(), rawDescription);

        boolean changed = false;
        if (hasText(summary.description())) {
            book.updateInfo(null, summary.description());
            changed = true;
        }
        if (hasText(summary.keyword())) {
            book.updateKeyword(summary.keyword());
            changed = true;
        }
        if (changed) {
            bookDao.updateBook(book);
        }

        return BookDto.Response.fromEntity(book);
    }

    /**
     * 3. 도서 수동/자동 DB 등록
     * - 1순위: 알라딘 API에서 상세 정보(페이지 수 포함) + 네이버 이미지로 저장
     * - 폴백: 알라딘 API 실패(쿼터 초과 등) 시 프론트에서 넘어온 네이버 검색 데이터로 저장
     *         (totalPages=0, AI 요약 없이 저장 → 책 상세 페이지는 항상 표시 가능)
     */
    @Transactional
    public BookDto.Response registerBook(BookDto.RegisterRequest request) {
        if (!bookDao.existsByIsbn(request.getIsbn())) {
            try {
                return fetchFromApiAndSave(request.getIsbn());
            } catch (Exception e) {
                // 알라딘 API 실패 시 네이버 검색 결과(request)로 폴백 저장
                log.warn("알라딘 API 실패 — 네이버 데이터로 폴백 저장 (isbn={}): {}", request.getIsbn(), e.getMessage());
                Book fallback = request.toEntity();
                bookDao.insertBook(fallback);
                return BookDto.Response.fromEntity(fallback);
            }
        }
        return getBookDetail(request.getIsbn());
    }

    /**
     * [내부 헬퍼 메서드] API에서 책을 찾아 DB에 강제 캐싱(저장)하는 로직
     * - 알라딘 API: 도서 상세 정보(페이지 수 포함)
     * - 네이버 API: 표지 이미지 URL (알라딘 이미지를 네이버 이미지로 교체)
     * - Spring AI: 알라딘 description 기반 AI 요약 소개글 + 핵심 키워드 생성
     */
    private BookDto.Response fetchFromApiAndSave(String isbn) {
        // 1. 알라딘 API를 통해 ISBN으로 상세 정보(페이지 수 포함) 조회
        BookDto.RegisterRequest apiData = aladinApiClient.searchByIsbn(isbn);

        if (apiData == null) {
            throw new IllegalArgumentException("제공되지 않는 도서(ISBN)입니다.");
        }

        // 2. 네이버 API에서 표지 이미지 URL 조회 후 교체
        String naverCoverUrl = naverApiClient.fetchCoverImageByIsbn(isbn);
        if (naverCoverUrl != null && !naverCoverUrl.isBlank()) {
            log.info("도서(ISBN:{}) 표지 이미지를 네이버 이미지로 교체합니다.", isbn);
            apiData.setCoverUrl(naverCoverUrl);
        } else {
            log.info("도서(ISBN:{}) 네이버 이미지 없음 - 알라딘 이미지 유지", isbn);
        }

        // 3. AI 소개/키워드는 상세 화면 렌더링 이후 별도 요청에서 생성한다.
        apiData.setDescription(null);
        apiData.setKeyword(null);

        // 4. 받아온 데이터를 기반으로 우리 DB에 Insert
        Book book = apiData.toEntity();
        bookDao.insertBook(book);

        // 5. 응답용 DTO로 변환하여 반환
        return BookDto.Response.fromEntity(book);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * [Update] 도서 정보 수정 (제목, 저자)
     */
    @Transactional
    public void updateBook(String isbn, BookDto.UpdateRequest request) {
        Book book = bookDao.selectBookByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다."));

        book.updateTitleAndAuthor(request.getTitle(), request.getAuthor());
        bookDao.updateBook(book);
    }

    /**
     * [Delete] 도서 판권 만료 처리 (Soft Delete)
     */
    @Transactional
    public void deleteBook(String isbn) {
        Book book = bookDao.selectBookByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다."));

        book.expireCopyright();
        bookDao.updateBook(book);
    }
}
