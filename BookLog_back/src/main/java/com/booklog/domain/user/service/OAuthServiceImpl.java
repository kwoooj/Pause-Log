package com.booklog.domain.user.service;

import com.booklog.domain.user.dao.UserDao;
import com.booklog.domain.user.dto.OAuthUserInfo;
import com.booklog.domain.user.dto.UserDto;
import com.booklog.domain.user.model.User;
import com.booklog.global.security.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 카카오 / 네이버 Authorization Code Flow 처리
 *
 * 보안 설계:
 *  - client_secret 은 서버에서만 사용 (프론트 미노출)
 *  - state 파라미터를 HttpOnly SameSite=Lax 쿠키로 검증 → CSRF 방지
 *  - 콜백에서 state 쿠키를 즉시 삭제 → 재사용 불가
 *  - 토큰 교환 이후 플랫폼 access_token 은 서버 메모리에서만 사용하며 저장하지 않음
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OAuthServiceImpl implements OAuthService {

    private static final String KAKAO_AUTH_URL  = "https://kauth.kakao.com/oauth/authorize";
    private static final String KAKAO_TOKEN_URL = "https://kauth.kakao.com/oauth/token";
    private static final String KAKAO_USER_URL  = "https://kapi.kakao.com/v2/user/me";

    private static final String NAVER_AUTH_URL  = "https://nid.naver.com/oauth2.0/authorize";
    private static final String NAVER_TOKEN_URL = "https://nid.naver.com/oauth2.0/token";
    private static final String NAVER_USER_URL  = "https://openapi.naver.com/v1/nid/me";

    private static final String STATE_COOKIE_NAME = "oauth_state";
    private static final int    STATE_COOKIE_TTL  = 5 * 60; // 5분

    @Value("${oauth.kakao.client-id:}")
    private String kakaoClientId;

    @Value("${oauth.kakao.client-secret:}")
    private String kakaoClientSecret;

    @Value("${oauth.kakao.redirect-uri:http://localhost:5173/oauth/kakao/callback}")
    private String kakaoRedirectUri;

    @Value("${oauth.naver.client-id:}")
    private String naverClientId;

    @Value("${oauth.naver.client-secret:}")
    private String naverClientSecret;

    @Value("${oauth.naver.redirect-uri:http://localhost:5173/oauth/naver/callback}")
    private String naverRedirectUri;

    private final UserDao            userDao;
    private final JwtTokenProvider   jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final RestTemplate       restTemplate;

    // ── Authorization URL 생성 ──────────────────────────────

    @Override
    public String getAuthorizationUrl(String provider, HttpServletResponse response) {
        String state = UUID.randomUUID().toString().replace("-", "");
        setStateCookie(response, state);

        return switch (provider.toLowerCase()) {
            case "kakao" -> buildKakaoAuthUrl(state);
            case "naver" -> buildNaverAuthUrl(state);
            default -> throw new IllegalArgumentException("지원하지 않는 OAuth 제공자: " + provider);
        };
    }

    private String buildKakaoAuthUrl(String state) {
        return KAKAO_AUTH_URL
                + "?response_type=code"
                + "&client_id=" + kakaoClientId
                + "&redirect_uri=" + kakaoRedirectUri
                + "&state=" + state;
    }

    private String buildNaverAuthUrl(String state) {
        return NAVER_AUTH_URL
                + "?response_type=code"
                + "&client_id=" + naverClientId
                + "&redirect_uri=" + naverRedirectUri
                + "&state=" + state;
    }

    // ── 콜백 처리 ───────────────────────────────────────────

    @Override
    @Transactional
    public UserDto.LoginResponse processCallback(
            String provider,
            String code,
            String state,
            HttpServletRequest request,
            HttpServletResponse response) {

        // 1. state 검증 (CSRF 방지)
        validateState(request, state);
        clearStateCookie(response);

        // 2. 플랫폼별 처리
        OAuthUserInfo info = switch (provider.toLowerCase()) {
            case "kakao" -> fetchKakaoUserInfo(code);
            case "naver" -> fetchNaverUserInfo(code, state);
            default -> throw new IllegalArgumentException("지원하지 않는 OAuth 제공자: " + provider);
        };

        // 3. DB 조회 후 없으면 자동 가입
        User user = userDao.selectUserByProviderAndProviderId(provider.toUpperCase(), info.getProviderId())
                .orElseGet(() -> registerSocialUser(provider.toUpperCase(), info));

        // 4. JWT 발급
        String accessToken = jwtTokenProvider.createToken(user.getUserId());
        String rawRefresh  = refreshTokenService.issue(user.getUserId());
        RefreshTokenServiceImpl.attachCookie(response, rawRefresh);

        return UserDto.LoginResponse.builder()
                .accessToken(accessToken)
                .userId(user.getUserId())
                .nickname(user.getNickname())
                .profileImage(user.getProfileImage())
                .bio(user.getBio())
                .provider(user.getProvider())
                .build();
    }

    // ── 카카오 ──────────────────────────────────────────────

    private OAuthUserInfo fetchKakaoUserInfo(String code) {
        String kakaoToken = exchangeKakaoToken(code);
        return parseKakaoUserInfo(kakaoToken);
    }

    private String exchangeKakaoToken(String code) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type",    "authorization_code");
        body.add("client_id",     kakaoClientId);
        body.add("client_secret", kakaoClientSecret);
        body.add("redirect_uri",  kakaoRedirectUri);
        body.add("code",          code);

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                KAKAO_TOKEN_URL,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<>() {}
        );

        if (res.getBody() == null || !res.getBody().containsKey("access_token")) {
            throw new RuntimeException("카카오 토큰 발급 실패");
        }
        return (String) res.getBody().get("access_token");
    }

    @SuppressWarnings("unchecked")
    private OAuthUserInfo parseKakaoUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                KAKAO_USER_URL,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {}
        );

        Map<String, Object> body = Optional.ofNullable(res.getBody())
                .orElseThrow(() -> new RuntimeException("카카오 사용자 정보 조회 실패"));

        String providerId = String.valueOf(body.get("id"));

        Map<String, Object> account = (Map<String, Object>) body.getOrDefault("kakao_account", Map.of());
        String emailRaw = (String) account.get("email");
        String email = (emailRaw != null && !emailRaw.isBlank()) ? emailRaw : null;

        Map<String, Object> profile = (Map<String, Object>) account.getOrDefault("profile", Map.of());
        String nickname     = (String) profile.getOrDefault("nickname", "카카오사용자");
        String profileImage = (String) profile.getOrDefault("profile_image_url", null);

        return OAuthUserInfo.builder()
                .providerId(providerId)
                .email(email)
                .nickname(nickname)
                .profileImage(profileImage)
                .build();
    }

    // ── 네이버 ──────────────────────────────────────────────

    private OAuthUserInfo fetchNaverUserInfo(String code, String state) {
        String naverToken = exchangeNaverToken(code, state);
        return parseNaverUserInfo(naverToken);
    }

    private String exchangeNaverToken(String code, String state) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type",    "authorization_code");
        body.add("client_id",     naverClientId);
        body.add("client_secret", naverClientSecret);
        body.add("code",          code);
        body.add("state",         state);
        // redirect_uri는 네이버 토큰 엔드포인트에서 필수가 아니며, 포함 시 등록값과 불일치하면 거부됨

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                NAVER_TOKEN_URL,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<>() {}
        );

        if (res.getBody() == null || !res.getBody().containsKey("access_token")) {
            throw new RuntimeException("네이버 토큰 발급 실패");
        }
        return (String) res.getBody().get("access_token");
    }

    @SuppressWarnings("unchecked")
    private OAuthUserInfo parseNaverUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                NAVER_USER_URL,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {}
        );

        Map<String, Object> body = Optional.ofNullable(res.getBody())
                .orElseThrow(() -> new RuntimeException("네이버 사용자 정보 조회 실패"));

        Map<String, Object> profile = (Map<String, Object>) body.getOrDefault("response", Map.of());
        String providerId   = (String) profile.getOrDefault("id", "");
        String emailRaw     = (String) profile.get("email");
        String email        = (emailRaw != null && !emailRaw.isBlank()) ? emailRaw : null;
        String nickname     = (String) profile.getOrDefault("name", "네이버사용자");
        String profileImage = (String) profile.getOrDefault("profile_image", null);

        return OAuthUserInfo.builder()
                .providerId(providerId)
                .email(email)
                .nickname(nickname)
                .profileImage(profileImage)
                .build();
    }

    // ── 자동 회원가입 ────────────────────────────────────────

    private User registerSocialUser(String provider, OAuthUserInfo info) {
        // userId = 제공자_providerId (예: KAKAO_12345678)
        // 네이버 providerId 최대 64자 + "NAVER_" 6자 = 최대 70자 → 100자 이내로 안전하게 자름
        String rawUserId = provider + "_" + info.getProviderId();
        String userId = rawUserId.length() > 100 ? rawUserId.substring(0, 100) : rawUserId;

        // userId 중복 시 뒤에 suffix 추가 (실제로 발생하기 어렵지만 방어 코드)
        if (userDao.existsByUserId(userId)) {
            String suffix = "_" + UUID.randomUUID().toString().substring(0, 6);
            userId = userId.substring(0, Math.min(userId.length(), 93)) + suffix; // 100자 초과 방지
        }

        User newUser = User.builder()
                .userId(userId)
                .email(info.getEmail())
                .nickname(info.getNickname())
                .profileImage(info.getProfileImage())
                .provider(provider)
                .providerId(info.getProviderId())
                .isDeleted(false)
                .build();

        userDao.insertSocialUser(newUser);
        return newUser;
    }

    // ── state 쿠키 유틸 ──────────────────────────────────────

    private void setStateCookie(HttpServletResponse response, String state) {
        // Servlet Cookie API는 SameSite를 지원하지 않으므로 Set-Cookie 헤더를 직접 작성.
        // addCookie()를 함께 쓰면 동일 이름 쿠키가 중복 발행되므로 헤더 방식 단독 사용.
        response.addHeader("Set-Cookie",
                STATE_COOKIE_NAME + "=" + state
                        + "; Path=/api/v1/auth/oauth"
                        + "; Max-Age=" + STATE_COOKIE_TTL
                        + "; HttpOnly"
                        + "; SameSite=Lax");
    }

    private void clearStateCookie(HttpServletResponse response) {
        // 설정 시와 동일한 속성(Path, HttpOnly, SameSite)으로 삭제해야 브라우저가 정상 삭제함
        response.addHeader("Set-Cookie",
                STATE_COOKIE_NAME + "="
                        + "; Path=/api/v1/auth/oauth"
                        + "; Max-Age=0"
                        + "; HttpOnly"
                        + "; SameSite=Lax");
    }

    private void validateState(HttpServletRequest request, String stateFromUrl) {
        if (request.getCookies() == null) {
            throw new IllegalArgumentException("OAuth state 쿠키가 없습니다. (CSRF 의심)");
        }
        for (Cookie c : request.getCookies()) {
            if (STATE_COOKIE_NAME.equals(c.getName())) {
                if (!c.getValue().equals(stateFromUrl)) {
                    throw new IllegalArgumentException("OAuth state 불일치. (CSRF 의심)");
                }
                return;
            }
        }
        throw new IllegalArgumentException("OAuth state 쿠키를 찾을 수 없습니다.");
    }
}
