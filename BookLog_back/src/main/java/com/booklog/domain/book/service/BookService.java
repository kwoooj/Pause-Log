package com.booklog.domain.book.service;

import java.util.List;
import com.booklog.domain.book.dto.BookDto;

public interface BookService {

	BookDto.SearchResult searchBooks(String keyword, int start, String queryType);
	
	List<BookDto.Response> searchLocalBooks(String keyword);
	
	BookDto.Response getBookDetail(String isbn);
	
	BookDto.Response registerBook(BookDto.RegisterRequest request);
	
	void updateBook(String isbn, BookDto.UpdateRequest request);
	
	void deleteBook(String isbn);
	
}
