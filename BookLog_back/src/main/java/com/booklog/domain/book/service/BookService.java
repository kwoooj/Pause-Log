package com.booklog.domain.book.service;

import java.util.List;
import com.booklog.domain.book.dto.BookDto;

public interface BookService {

	BookDto.SearchResult searchBooks(String keyword, int start, String queryType);
	
	List<BookDto.Response> searchLocalBooks(String keyword);
	
	BookDto.Response getBookDetail(String isbn);

	BookDto.Response generateBookSummary(String isbn);
	
	BookDto.Response registerBook(BookDto.RegisterRequest request);

	/*
	 * 역할: 최근 7일 인기 도서 Top 5를 컨트롤러에 제공하는 읽기 전용 계약이다.
	 */
	List<BookDto.PopularResponse> getPopularBooks();
	
	void updateBook(String isbn, BookDto.UpdateRequest request);
	
	void deleteBook(String isbn);
	
}
