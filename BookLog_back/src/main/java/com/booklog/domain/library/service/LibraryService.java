package com.booklog.domain.library.service;

import java.util.List;
import com.booklog.domain.library.dto.LibraryDto;
import com.booklog.domain.library.model.ReadingStatus;

public interface LibraryService {
	Integer addBookToLibrary(String userId, LibraryDto.AddRequest request);
	List<LibraryDto.Response> getMyLibrary(String userId, ReadingStatus status, String sort);
	void updateReadingProgress(String userId, Integer userBookId, LibraryDto.UpdateProgressRequest request);
	void removeBookFromLibrary(String userId, Integer userBookId);
	List<LibraryDto.StatusHistoryResponse> getMyStatusHistory(String userId, int page, int size);
}
