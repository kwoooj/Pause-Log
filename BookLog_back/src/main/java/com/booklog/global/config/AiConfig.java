package com.booklog.global.config;

import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    /**
     * ChatClient 빈 — Spring AI의 핵심 추상화
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    /**
     * Apache HttpClient 5 빈.
     *
     * Spring AI 1.0.0 의 OpenAiChatAutoConfiguration 이 이 빈을 감지하면
     * 자동으로 HttpComponentsClientHttpRequestFactory 로 교체한다.
     *
     * 기본 HttpURLConnection(SimpleClientHttpRequestFactory)은 POST 스트리밍 모드에서
     * GMS SSAFY 의 리다이렉트/인증 응답(401)을 처리하지 못하고 HttpRetryException 을 던진다.
     * Apache HttpClient 5는 리다이렉트 후에도 Authorization 헤더를 유지하며 정상 처리한다.
     */
    @Bean
    public HttpClient apacheHttpClient() {
        return HttpClients.createDefault();
    }
}
