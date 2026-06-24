package com.booklog.domain.library.dao;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.booklog.domain.library.dto.LibraryDto;
import com.booklog.domain.library.model.ReadingStatus;
import com.booklog.domain.library.model.UserBook;

@Mapper
public interface UserBookDao {
    
    // 내 서재에 책 등록
    void insertUserBook(UserBook userBook);
    
    // 특정 유저 서재의 도서 존재 여부 체크 (동일 도서 중복 등록 방지)
    boolean existsByUserIdAndIsbn(@Param("userId") String userId, @Param("isbn") String isbn);
    
    // 비즈니스 검증용 순수 엔티티 단건 조회
    Optional<UserBook> selectUserBookById(Integer userBookId);
    
    // 특정 유저가 가진 특정 책 엔티티 조회
    Optional<UserBook> selectUserBookByUserIdAndIsbn(@Param("userId") String userId, @Param("isbn") String isbn);

    /**
     * 내 서재 목록 조회 (도서 메타데이터 JOIN 포함)
     * @param status 필터링 조건 (WISH, READING, COMPLETED가 null이면 전체 조회)
     */
    List<LibraryDto.Response> selectLibraryList(
            @Param("userId") String userId,
            @Param("status") ReadingStatus status,
            @Param("sort") String sort);
            
    // 읽기 세션 종료 시 current_page만 업데이트 (상태 히스토리 미포함)
    void updateCurrentPage(@Param("userBookId") int userBookId, @Param("currentPage") int currentPage);

    // 서재 내 상태 및 페이지 업데이트
    void updateUserBookProgress(UserBook userBook);
    
    // 서재에서 도서 제외 (Delete)
    void deleteUserBook(Integer userBookId);

    // 책 상태 히스토리 (서재 등록 기준 최신순)
    List<LibraryDto.StatusHistoryResponse> selectStatusHistory(
            @Param("userId") String userId,
            @Param("offset") int offset,
            @Param("limit") int limit);
}