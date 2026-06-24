package com.booklog.domain.pauselog.service;

import java.util.List;
import com.booklog.domain.pauselog.dto.PauseLogDto;

public interface PauseLogService {
	Integer createLog(String userId, PauseLogDto.CreateRequest request);
	
	PauseLogDto.Response getLogDetail(Integer logId, String requestUserId);
	
	List<PauseLogDto.Response> getLogsOfBook(String isbn, String userId, int page, int size);
	
	List<PauseLogDto.Response> getMyLogs(String userId, int page, int size);
	
	/*
	 * [오류 교정 7번 - 책 상세 나의 기록 전용 서비스 계약]
	 * 역할: 인증된 사용자와 ISBN을 함께 조건으로 사용해 다른 사용자의 로그가 섞이지 않게 조회한다.
	 */
	/*
	 * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 서비스 계약]
	 * 역할: 책 상세의 나의 기록 조회에 허용된 정렬 기준을 함께 전달한다.
	 */
	PauseLogDto.PageResponse getMyLogsOfBook(String userId, String isbn, int page, int size, String sort);
	
	void updateLog(Integer logId, String userId, PauseLogDto.UpdateRequest request);
	
	void deleteLog(Integer logId, String userId);
}
