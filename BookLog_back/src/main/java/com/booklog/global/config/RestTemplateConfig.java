package com.booklog.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);

        RestTemplate restTemplate = new RestTemplate(factory);

        // 알라딘 TTB API는 JSON 응답에 Content-Type: text/html을 달아서 반환하는 고질적 버그가 있음.
        // 기본 MappingJackson2HttpMessageConverter는 application/json만 처리하므로
        // text/html도 허용하는 커스텀 컨버터를 추가한다.
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setSupportedMediaTypes(List.of(
                MediaType.APPLICATION_JSON,
                MediaType.TEXT_HTML,
                new MediaType("application", "*+json")
        ));
        restTemplate.getMessageConverters().add(0, converter);

        return restTemplate;
    }
}