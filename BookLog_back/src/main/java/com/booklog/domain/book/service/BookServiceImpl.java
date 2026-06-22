package com.booklog.domain.book.service;

import com.booklog.domain.book.dao.BookDao;
import com.booklog.domain.book.dto.BookDto;
import com.booklog.domain.book.model.Book;
import com.booklog.external.aladin.AladinApiClient; // 이전에 설계하신 외부 연동 클래스 가정
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookServiceImpl implements BookService {

    private final BookDao bookDao;
    private final AladinApiClient aladinApiClient; 

    /**
     * 1. 외부 도서 검색 (알라딘 API 다이렉트 호출)
     */
    public BookDto.SearchResult searchBooks(String keyword, int start, String queryType) {
        return aladinApiClient.searchBooks(keyword, start, queryType);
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
     * - 2순위: DB에 없으면 알라딘 API에서 단건 조회 후 우리 DB에 영구 적재(On-Demand)
     */
    @Transactional // 쓰기(Insert)가 발생할 수 있으므로 트랜잭션 활성화
    public BookDto.Response getBookDetail(String isbn) {
        return bookDao.selectBookByIsbn(isbn)
                .map(BookDto.Response::fromEntity) // DB에 있으면 바로 반환
                .orElseGet(() -> fetchFromApiAndSave(isbn)); // DB에 없으면 API 호출 후 저장 로직 실행
    }

    /**
     * 3. 도서 수동/자동 DB 등록
     * - 클라이언트가 명시적으로 특정 책을 서재에 담거나 소통방을 열 때 호출됩니다.
     */
    @Transactional
    public BookDto.Response registerBook(BookDto.RegisterRequest request) {
        if (!bookDao.existsByIsbn(request.getIsbn())) {
            Book book = request.toEntity();
            bookDao.insertBook(book);
        }
        // 저장 후 등록된 정보를 그대로 반환
        return getBookDetail(request.getIsbn());
    }

    /**
     * [내부 헬퍼 메서드] API에서 책을 찾아 DB에 강제 캐싱(저장)하는 로직
     */
    private BookDto.Response fetchFromApiAndSave(String isbn) {
        // 1. 알라딘 API를 통해 ISBN으로 정확히 단건 정보 조회
        BookDto.RegisterRequest apiData = aladinApiClient.searchByIsbn(isbn);
        
        if (apiData == null) {
            throw new IllegalArgumentException("제공되지 않는 도서(ISBN)입니다.");
        }
        
        // 2. 받아온 데이터를 기반으로 우리 DB에 Insert
        Book book = apiData.toEntity();
        bookDao.insertBook(book);
        
        // 3. 응답용 DTO로 변환하여 반환
        return BookDto.Response.fromEntity(book);
    }
    
    /**
     * [Update] 도서 정보 수정 (제목, 저자)
     */
    @Transactional
    public void updateBook(String isbn, BookDto.UpdateRequest request) {
        Book book = bookDao.selectBookByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다."));
        
        book.updateTitleAndAuthor(request.getTitle(), request.getAuthor());
        bookDao.updateBook(book); // DB 반영
    }
    
    /**
     * [Delete] 도서 판권 만료 처리 (Soft Delete)
     */
    @Transactional
    public void deleteBook(String isbn) {
        Book book = bookDao.selectBookByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도서입니다."));
        
        book.expireCopyright(); // isDeleted = true 처리
        bookDao.updateBook(book); // DB 반영
    }
}
