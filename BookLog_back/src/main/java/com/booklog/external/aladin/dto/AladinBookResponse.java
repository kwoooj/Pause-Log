package com.booklog.external.aladin.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class AladinBookResponse {
    private String title;
    private String author;
    private String publisher;
    private String pubDate;
    private String isbn;       // 10자리 ISBN (구버전 방어용)
    private String isbn13;     // 13자리 ISBN (메인)
    private String cover;
    private String description;
    private SubInfo subInfo;   // 페이지 수 등 부가 정보 객체

    @Getter
    @Setter
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubInfo {
        private Integer itemPage; // 총 페이지 수
    }
}