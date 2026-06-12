package com.booklog.domain.report.event;

import lombok.Getter;

@Getter
public class BookCompletedEvent {
    private final String userId;
    private final String isbn;
    private final String bookTitle;
    /** PENDING 레코드를 미리 삽입한 경우 설정. null이면 리스너가 DB에서 조회. */
    private final Integer reportId;

    /** PENDING 레코드 없이 발행하는 경우 (reportId = null) */
    public BookCompletedEvent(String userId, String isbn, String bookTitle) {
        this.userId    = userId;
        this.isbn      = isbn;
        this.bookTitle = bookTitle;
        this.reportId  = null;
    }

    /** PENDING 레코드를 미리 INSERT한 후 발행하는 경우 */
    public BookCompletedEvent(String userId, String isbn, String bookTitle, Integer reportId) {
        this.userId    = userId;
        this.isbn      = isbn;
        this.bookTitle = bookTitle;
        this.reportId  = reportId;
    }
}
