package com.booklog.external.naver;

import com.booklog.domain.book.dto.BookDto;
import com.booklog.external.naver.dto.NaverBookResponse;
import com.booklog.external.naver.dto.NaverSearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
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
public class NaverApiClient {

    private static final String SEARCH_URL = "https://openapi.naver.com/v1/search/book.json";
    private static final String ADVANCED_SEARCH_URL = "https://openapi.naver.com/v1/search/book_adv.json";

    private final RestTemplate restTemplate;

    @Value("${naver.client-id}")
    private String clientId;

    @Value("${naver.client-secret}")
    private String clientSecret;

    /**
     * 1. 네이버 책 검색 API - 키워드 검색
     * @param keyword 검색어
     * @param start   시작 위치 (1-based)
     */
    public BookDto.SearchResult searchBooks(String keyword, int start) {
        URI uri = UriComponentsBuilder.fromUriString(SEARCH_URL)
                .queryParam("query", keyword)
                .queryParam("display", 10)
                .queryParam("start", start)
                .queryParam("sort", "sim") // 정확도순 정렬
                .build()
                .encode()
                .toUri();

        NaverSearchResponse response = getForObject(uri, NaverSearchResponse.class);

        if (response == null || response.getItems() == null) {
            return BookDto.SearchResult.builder()
                    .totalCount(0)
                    .items(Collections.emptyList())
                    .build();
        }

        log.info("네이버 API 검색 성공 - 총 {}건 중 {}건 조회 (start={})",
                response.getTotal(), response.getItems().size(), start);

        List<BookDto.Response> items = response.getItems().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());

        return BookDto.SearchResult.builder()
                .totalCount(response.getTotal())
                .items(items)
                .build();
    }

    /**
     * 2. 네이버 책 검색 API - ISBN 기준 단건 조회
     * 네이버 고급 검색(book_adv)을 사용하여 ISBN으로 정확한 단건을 조회한다.
     * @param isbn ISBN13 (또는 ISBN10)
     * @return BookDto.RegisterRequest (coverUrl에 네이버 이미지 URL 포함)
     */
    public BookDto.RegisterRequest searchByIsbn(String isbn) {
        URI uri = UriComponentsBuilder.fromUriString(ADVANCED_SEARCH_URL)
                .queryParam("d_isbn", isbn)
                .build()
                .encode()
                .toUri();

        NaverSearchResponse response = getForObject(uri, NaverSearchResponse.class);

        if (response == null || response.getItems() == null || response.getItems().isEmpty()) {
            log.warn("네이버 API - ISBN({})에 해당하는 도서를 찾지 못했습니다.", isbn);
            return null;
        }

        NaverBookResponse item = response.getItems().get(0);
        return toRegisterRequestDto(item);
    }

    /**
     * 3. ISBN으로 네이버 커버 이미지 URL만 조회 (알라딘 데이터에 이미지를 덮어쓸 때 사용)
     * @return 네이버 이미지 URL, 없으면 null
     */
    public String fetchCoverImageByIsbn(String isbn) {
        try {
            URI uri = UriComponentsBuilder.fromUriString(ADVANCED_SEARCH_URL)
                    .queryParam("d_isbn", isbn)
                    .build()
                    .encode()
                    .toUri();

            NaverSearchResponse response = getForObject(uri, NaverSearchResponse.class);

            if (response != null && response.getItems() != null && !response.getItems().isEmpty()) {
                String imageUrl = response.getItems().get(0).getImage();
                log.info("네이버 API - ISBN({}) 표지 이미지 조회 성공", isbn);
                return imageUrl;
            }
        } catch (Exception e) {
            log.warn("네이버 API - ISBN({}) 표지 이미지 조회 실패: {}", isbn, e.getMessage());
        }
        return null;
    }

    // ==========================================================
    // [내부 헬퍼 메서드]
    // ==========================================================

    /**
     * 네이버 API 호출 시 필수 인증 헤더(X-Naver-Client-Id, X-Naver-Client-Secret)를 추가하여 요청한다.
     */
    private <T> T getForObject(URI uri, Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Naver-Client-Id", clientId);
        headers.set("X-Naver-Client-Secret", clientSecret);

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        ResponseEntity<T> response = restTemplate.exchange(uri, HttpMethod.GET, entity, responseType);
        return response.getBody();
    }

    private BookDto.Response toResponseDto(NaverBookResponse item) {
        // 네이버 title은 HTML 태그를 포함할 수 있으므로 제거
        String cleanTitle = item.getTitle() != null ? item.getTitle().replaceAll("<[^>]*>", "") : "";
        String cleanAuthor = item.getAuthor() != null ? item.getAuthor().replaceAll("<[^>]*>", "") : "";

        return BookDto.Response.builder()
                .isbn(item.getIsbn13())
                .title(cleanTitle)
                .author(cleanAuthor)
                .publisher(item.getPublisher())
                .coverUrl(item.getImage())
                .description(item.getDescription())
                .totalPages(0) // 네이버 API는 페이지 수를 제공하지 않음
                .build();
    }

    private BookDto.RegisterRequest toRegisterRequestDto(NaverBookResponse item) {
        String cleanTitle = item.getTitle() != null ? item.getTitle().replaceAll("<[^>]*>", "") : "";
        String cleanAuthor = item.getAuthor() != null ? item.getAuthor().replaceAll("<[^>]*>", "") : "";

        BookDto.RegisterRequest request = new BookDto.RegisterRequest();
        request.setIsbn(item.getIsbn13());
        request.setTitle(cleanTitle);
        request.setAuthor(cleanAuthor);
        request.setPublisher(item.getPublisher());
        request.setCoverUrl(item.getImage());
        request.setDescription(item.getDescription());
        request.setTotalPages(0); // 네이버 API는 페이지 수를 제공하지 않음
        return request;
    }
}
