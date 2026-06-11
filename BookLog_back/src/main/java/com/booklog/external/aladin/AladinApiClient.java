package com.booklog.external.aladin;

import com.booklog.domain.book.dto.BookDto;
import com.booklog.external.aladin.dto.AladinBookResponse;
import com.booklog.external.aladin.dto.AladinSearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class AladinApiClient {

    private final RestTemplate restTemplate;

    @Value("${aladin.ttb-key}")
    private String ttbKey;

    /**
     * 1. 알라딘 API 도서 리스트 검색 (ItemSearch)
     * @param start 알라딘 API start 파라미터 (1-based)
     */
    public BookDto.SearchResult searchBooks(String keyword, int start, String queryType) {
        URI uri = UriComponentsBuilder.fromUriString("https://www.aladin.co.kr/ttb/api/ItemSearch.aspx")
                .queryParam("ttbkey", ttbKey)
                .queryParam("Query", keyword)
                .queryParam("QueryType", queryType)
                .queryParam("MaxResults", 10)
                .queryParam("start", start)
                .queryParam("SearchTarget", "Book")
                .queryParam("output", "js")
                .queryParam("Version", "20131101")
                .queryParam("OptResult", "itemPage")
                .build()
                .encode()
                .toUri();

        AladinSearchResponse response = restTemplate.getForObject(uri, AladinSearchResponse.class);

        if (response == null || response.getItem() == null) {
            return BookDto.SearchResult.builder()
                    .totalCount(0)
                    .items(Collections.emptyList())
                    .build();
        }

        log.info("알라딘 API 검색 성공 - 총 {}건 중 {}건 조회 (start={})",
                response.getTotalResults(), response.getItem().size(), start);

        List<BookDto.Response> items = response.getItem().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());

        return BookDto.SearchResult.builder()
                .totalCount(response.getTotalResults())
                .items(items)
                .build();
    }

    /**
     * 2. 알라딘 API ISBN 기준 단건 상세 조회 (ItemLookUp)
     */
    public BookDto.RegisterRequest searchByIsbn(String isbn) {
        URI uri = UriComponentsBuilder.fromUriString("https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx")
                .queryParam("ttbkey", ttbKey)
                .queryParam("ItemId", isbn)
                .queryParam("ItemIdType", "ISBN13") // ISBN13을 기준으로 검색
                .queryParam("output", "js")
                .queryParam("Version", "20131101")
                .queryParam("OptResult", "itemPage") // 상세 조회에도 페이지 수 포함
                .build()
                .encode()
                .toUri();

        AladinSearchResponse response = restTemplate.getForObject(uri, AladinSearchResponse.class);

        if (response == null || response.getItem() == null || response.getItem().isEmpty()) {
            return null; // Service 계층에서 예외를 던지도록 null 반환
        }

        // 단건 조회의 첫 번째 결과물을 DB 등록용 DTO로 매핑하여 반환
        AladinBookResponse item = response.getItem().get(0);
        return toRegisterRequestDto(item);
    }

    // ==========================================================
    // [내부 헬퍼 메서드: 알라딘 객체 -> BookLog DTO 변환]
    // ==========================================================

    private BookDto.Response toResponseDto(AladinBookResponse item) {
        return BookDto.Response.builder()
                .isbn(getValidIsbn(item))
                .title(item.getTitle())
                .author(item.getAuthor())
                .publisher(item.getPublisher())
                .coverUrl(item.getCover())
                .description(item.getDescription())
                .totalPages(getTotalPages(item))
                .build();
    }

    private BookDto.RegisterRequest toRegisterRequestDto(AladinBookResponse item) {
        BookDto.RegisterRequest request = new BookDto.RegisterRequest();
        request.setIsbn(getValidIsbn(item));
        request.setTitle(item.getTitle());
        request.setAuthor(item.getAuthor());
        request.setPublisher(item.getPublisher());
        request.setCoverUrl(item.getCover());
        request.setDescription(item.getDescription());
        request.setTotalPages(getTotalPages(item));
        return request;
    }

    // ISBN13이 비어있을 경우 ISBN10으로 폴백
    private String getValidIsbn(AladinBookResponse item) {
        return (item.getIsbn13() != null && !item.getIsbn13().isBlank()) ? item.getIsbn13() : item.getIsbn();
    }

    // 총 페이지 수 null 방어 로직 (알라딘에서 안 주는 경우 기본값 0)
    private int getTotalPages(AladinBookResponse item) {
        if (item.getSubInfo() != null && item.getSubInfo().getItemPage() != null) {
            return item.getSubInfo().getItemPage();
        }
        return 0; 
    }
}
