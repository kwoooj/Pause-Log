package com.booklog.external.naver.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class NaverBookResponse {
    private String title;
    private String author;
    private String publisher;
    private String pubdate;
    private String isbn;        // 네이버는 "ISBN10 ISBN13" 형태로 공백 구분하여 반환
    private String image;       // 책 표지 이미지 URL
    private String description;

    /**
     * 네이버 ISBN 필드는 "ISBN10 ISBN13" 형태이므로 ISBN13을 추출한다.
     * ISBN13이 없는 경우 ISBN10을 반환한다.
     */
    public String getIsbn13() {
        if (isbn == null || isbn.isBlank()) return null;
        String[] parts = isbn.trim().split("\\s+");
        for (String part : parts) {
            if (part.length() == 13) return part;
        }
        // 13자리 없으면 첫 번째 값 반환
        return parts[0];
    }
}
