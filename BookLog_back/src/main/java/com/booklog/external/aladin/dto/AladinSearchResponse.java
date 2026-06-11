package com.booklog.external.aladin.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class AladinSearchResponse {
    private int totalResults;
    private List<AladinBookResponse> item;
}