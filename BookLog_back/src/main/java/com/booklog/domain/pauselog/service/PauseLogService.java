package com.booklog.domain.pauselog.service;

import java.util.List;
import com.booklog.domain.pauselog.dto.PauseLogDto;

public interface PauseLogService {
	Integer createLog(String userId, PauseLogDto.CreateRequest request);
	PauseLogDto.Response getLogDetail(Integer logId, String requestUserId);
	List<PauseLogDto.Response> getLogsOfBook(String isbn, String userId, int page, int size);
	List<PauseLogDto.Response> getMyLogs(String userId, int page, int size);
	void updateLog(Integer logId, String userId, PauseLogDto.UpdateRequest request);
	void deleteLog(Integer logId, String userId);
}
