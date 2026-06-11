package com.booklog.domain.book.dao;

import org.apache.ibatis.annotations.Mapper;
import com.booklog.domain.book.model.Book;

import java.util.List;
import java.util.Optional;

@Mapper
public interface BookDao {
    
    // 도서 DB 등록
    void insertBook(Book book);
    
    // ISBN으로 단건 상세 조회 (Optional 래핑으로 Null 처리 안전성 확보)
    Optional<Book> selectBookByIsbn(String isbn);
    
    // [추가] 유저 친화적인 제목 또는 저자 포함 검색 (DB 내부 검색)
    List<Book> searchBooksByKeyword(String keyword);
    
    // DB 내 도서 존재 여부 확인 (중복 등록 방지)
    boolean existsByIsbn(String isbn);
    
    // [추가] 도서 정보 업데이트 (수정 및 Soft Delete 겸용)
    void updateBook(Book book);
    
}