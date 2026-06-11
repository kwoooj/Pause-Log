package com.booklog.domain.report.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class BookCompletedEvent {
    private final String userId;
    private final String isbn;
    private final String bookTitle;
}
