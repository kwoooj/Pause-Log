package com.booklog.domain.pauselog.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.pauselog.model.PauseLog;

@Mapper
public interface PauseLogDao {
    
    // 로그 생성 (Insert 후 생성된 logId를 객체에 매핑)
    void insertLog(PauseLog pauseLog);
    
    // 로그 단건 조회 (엔티티 반환용, 권한/수정 체크용)
    Optional<PauseLog> selectLogById(Integer logId);

    // 단건 상세 조회 (DTO 반환용 - 닉네임 조인 포함)
    Optional<PauseLogDto.Response> selectLogDetail(
            @Param("logId") Integer logId,
            @Param("userId") String userId);
    
    // 특정 책의 '공개된' 로그 목록 조회 (커뮤니티/목차별 소통용)
    List<PauseLogDto.Response> selectPublicLogsByIsbn(
            @Param("isbn") String isbn,
            @Param("userId") String userId,
            @Param("offset") int offset,
            @Param("limit") int limit);
            
    // 내가 작성한 모든 로그 목록 조회 (마이페이지용)
    List<PauseLogDto.Response> selectMyLogs(
            @Param("userId") String userId,
            @Param("offset") int offset, 
            @Param("limit") int limit);

    /*
     * [오류 교정 7번 - 책 상세 나의 기록 페이지 조회]
     * 역할: 마이페이지 전체 조회와 분리하여, 현재 로그인 사용자의 특정 ISBN 로그만 페이지 단위로 조회한다.
     */
    List<PauseLogDto.Response> selectMyLogsByIsbn(
            @Param("userId") String userId,
            @Param("isbn") String isbn,
            @Param("offset") int offset,
            @Param("limit") int limit,
            /*
             * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 DAO 파라미터]
             * 역할: 서비스에서 검증된 정렬 기준을 MyBatis choose 분기에 전달한다.
             */
            @Param("sort") String sort);
            
    // 로그 수정
    void updateLog(PauseLog pauseLog);
    
    // 로그 삭제 (Soft Delete)
    void deleteLog(Integer logId);
    
    // ==========================================================
    // [Spring Batch 주간 리포트용 메서드 추가]
    // ==========================================================
    
    /**
     * 특정 기간 동안 퍼즈 로그를 1개 이상 작성한 유저의 ID 목록을 중복 없이 조회
     * @param startDate 조회 시작일
     * @param endDate 조회 종료일
     */
    List<String> selectUsersWithLogsBetween(
            @Param("startDate") LocalDate startDate, 
            @Param("endDate") LocalDate endDate);

    /**
     * 특정 유저가 지정한 기간 동안 작성한 퍼즈 로그 목록 조회 (AI 요약 프롬프트 제공용)
     * @param userId 대상 유저 ID
     * @param startDate 조회 시작일
     * @param endDate 조회 종료일
     */
    List<PauseLogDto.Response> selectLogsByUserAndDate(
            @Param("userId") String userId, 
            @Param("startDate") LocalDate startDate, 
            @Param("endDate") LocalDate endDate);
    
    /*
     * 인용구 후보군 조회
     */
    List<PauseLog> selectMatchCandidates(
            @Param("isbn") String isbn,
            @Param("excludeUserId") String excludeUserId,
            @Param("startPage") int startPage,
            @Param("endPage") int endPage);
     
    /**
     * 특정 유저가 특정 도서에 작성한 모든 퍼즈 로그 조회 (완독 리포트 생성용)
     */
    List<PauseLogDto.Response> selectLogsByUserAndIsbn(
            @Param("userId") String userId,
            @Param("isbn") String isbn);

    int countLogsByUserAndIsbn(@Param("userId") String userId, @Param("isbn") String isbn);
}
