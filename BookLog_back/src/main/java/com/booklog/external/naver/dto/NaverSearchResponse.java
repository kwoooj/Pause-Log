package com.booklog.external.naver.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class NaverSearchResponse {
    private int total;      // 전체 검색 결과 수
    private int start;      // 검색 시작 위치
    private int display;    // 한 번에 표시할 검색 결과 수
    private List<NaverBookResponse> items;
}
