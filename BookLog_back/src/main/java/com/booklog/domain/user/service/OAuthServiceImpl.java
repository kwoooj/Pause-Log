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
 *
 * 소셜 회원탈퇴 재인증 설계:
 *  - 기존 로그인 state 쿠키(oauth_state)와 별도 쿠키(oauth_reauth_state) 사용 → 흐름 충돌 방지
 *  - 재인증 콜백에서 DB의 providerId == 재인증으로 반환된 providerId 비교 → 다른 계정으로 탈퇴 시도 차단
 *  - 카카오 연동 해제: Admin Key 방식 (사용자 access_token 불필요)
 *  - 네이버 연동 해제: 재인증 시 발급된 access_token 즉시 사용 후 폐기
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

    private static final String STATE_COOKIE_NAME        = "oauth_state";
    private static final String REAUTH_STATE_COOKIE_NAME = "oauth_reauth_state";
    private static final int    STATE_COOKIE_TTL          = 5 * 60; // 5분

    // ── 카카오 unlink API ────────────────────────────────────
    private static final String KAKAO_UNLINK_URL = "https://kapi.kakao.com/v1/user/unlink";
    // ── 네이버 token 삭제 API ────────────────────────────────
    private static final String NAVER_TOKEN_DELETE_URL = "https://nid.naver.com/oauth2.0/token";

    @Value("${oauth.kakao.client-id:}")
    private String kakaoClientId;

    @Value("${oauth.kakao.client-secret:}")
    private String kakaoClientSecret;

    @Value("${oauth.kakao.redirect-uri:http://localhost:5173/oauth/kakao/callback}")
    private String kakaoRedirectUri;

    /** 탈퇴 재인증 전용 redirect URI (콜백 경로 분리) */
    @Value("${oauth.kakao.reauth-redirect-uri:http://localhost:5173/oauth/kakao/reauth-withdraw/callback}")
    private String kakaoReauthRedirectUri;

    /** 카카오 Admin Key — 서버→카카오 앱 연동 해제에 사용 (절대 프론트 노출 금지) */
    @Value("${oauth.kakao.admin-key:}")
    private String kakaoAdminKey;

    @Value("${oauth.naver.client-id:}")
    private String naverClientId;

    @Value("${oauth.naver.client-secret:}")
    private String naverClientSecret;

    @Value("${oauth.naver.redirect-uri:http://localhost:5173/oauth/naver/callback}")
    private String naverRedirectUri;

    /** 탈퇴 재인증 전용 redirect URI (콜백 경로 분리) */
    @Value("${oauth.naver.reauth-redirect-uri:http://localhost:5173/oauth/naver/reauth-withdraw/callback}")
    private String naverReauthRedirectUri;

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

        // 3. DB 조회 후 없으면 자동 가입 (신규 여부 추적)
        boolean[] isNew = { false };
        User user = userDao.selectUserByProviderAndProviderId(provider.toUpperCase(), info.getProviderId())
                .orElseGet(() -> {
                    isNew[0] = true;
                    return registerSocialUser(provider.toUpperCase(), info);
                });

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
                .isNewUser(isNew[0])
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
        String nickname     = (String) profile.getOrDefault("nickname", "네이버사용자");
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

    // ── 소셜 회원탈퇴 재인증 ─────────────────────────────────

    /**
     * Step 1: 소셜 탈퇴용 재인증 URL 발급
     *  - 일반 로그인용 state 쿠키(oauth_state)와 분리된 쿠키(oauth_reauth_state) 사용
     *  - redirect_uri 도 reauth 전용 경로로 분리 → 로그인 콜백과 혼용 불가
     */
    @Override
    public String getReauthWithdrawUrl(String provider, String currentUserId,
                                       HttpServletResponse response) {
        // currentUserId null/blank 이면 인증되지 않은 요청 → 즉시 거부
        if (currentUserId == null || currentUserId.isBlank()) {
            throw new IllegalArgumentException("인증된 사용자만 재인증 URL을 요청할 수 있습니다.");
        }

        String state = UUID.randomUUID().toString().replace("-", "");
        setReauthStateCookie(response, state);

        return switch (provider.toLowerCase()) {
            case "kakao" -> buildKakaoReauthUrl(state);
            case "naver" -> buildNaverReauthUrl(state);
            default -> throw new IllegalArgumentException("지원하지 않는 OAuth 제공자: " + provider);
        };
    }

    private String buildKakaoReauthUrl(String state) {
        return KAKAO_AUTH_URL
                + "?response_type=code"
                + "&client_id=" + kakaoClientId
                + "&redirect_uri=" + kakaoReauthRedirectUri
                + "&state=" + state;
    }

    private String buildNaverReauthUrl(String state) {
        return NAVER_AUTH_URL
                + "?response_type=code"
                + "&client_id=" + naverClientId
                + "&redirect_uri=" + naverReauthRedirectUri
                + "&state=" + state;
    }

    /**
     * Step 2: 소셜 탈퇴 재인증 콜백 처리
     *  1. reauth state 쿠키 검증 (CSRF 방지)
     *  2. authorization code → access_token 교환
     *  3. access_token → providerId 조회
     *  4. DB의 현재 유저 providerId == 재인증된 providerId 비교 (다른 계정으로 탈퇴 시도 차단)
     *  5. 소셜 연동 해제 API 호출 (카카오: admin key, 네이버: access_token)
     *  6. DB soft-delete
     */
    @Override
    @Transactional
    public void processReauthWithdraw(
            String provider,
            String code,
            String state,
            String currentUserId,
            HttpServletRequest request,
            HttpServletResponse response) {

        // 1. reauth state 쿠키 검증
        validateReauthState(request, state);
        clearReauthStateCookie(response);

        // 2. DB에서 현재 유저 조회
        User user = userDao.selectUserById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));

        if (user.isDeleted()) {
            throw new IllegalArgumentException("이미 탈퇴한 계정입니다.");
        }

        String normalizedProvider = provider.toUpperCase();
        if (!normalizedProvider.equals(user.getProvider())) {
            throw new IllegalArgumentException(
                    "재인증 제공자(" + normalizedProvider + ")와 가입 제공자(" + user.getProvider() + ")가 다릅니다.");
        }

        // 3. authorization code → access_token + providerId
        switch (provider.toLowerCase()) {
            case "kakao" -> processKakaoReauthWithdraw(code, user);
            case "naver" -> processNaverReauthWithdraw(code, state, user);
            default -> throw new IllegalArgumentException("지원하지 않는 OAuth 제공자: " + provider);
        }

        // 6. DB soft-delete (연동 해제 성공 후 처리)
        userDao.deleteUser(currentUserId);
    }

    /** 카카오 재인증 탈퇴: code → providerId 검증 → Admin Key로 연동 해제 */
    private void processKakaoReauthWithdraw(String code, User user) {
        // access_token 교환 (reauth redirect_uri 사용)
        String accessToken = exchangeKakaoTokenWithReauthUri(code);
        OAuthUserInfo info  = parseKakaoUserInfo(accessToken);

        // 4. providerId 일치 검증 — 다른 카카오 계정으로 탈퇴 시도 차단
        if (!user.getProviderId().equals(info.getProviderId())) {
            throw new IllegalArgumentException("재인증된 카카오 계정이 가입 계정과 다릅니다.");
        }

        // 5. 카카오 앱 연동 해제 (Admin Key 방식)
        unlinkKakao(user.getProviderId());
    }

    /** 카카오 토큰 교환 — reauth 전용 redirect_uri 사용 */
    private String exchangeKakaoTokenWithReauthUri(String code) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type",    "authorization_code");
        body.add("client_id",     kakaoClientId);
        body.add("client_secret", kakaoClientSecret);
        body.add("redirect_uri",  kakaoReauthRedirectUri);
        body.add("code",          code);

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                KAKAO_TOKEN_URL,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<>() {}
        );

        if (res.getBody() == null || !res.getBody().containsKey("access_token")) {
            throw new RuntimeException("카카오 재인증 토큰 발급 실패");
        }
        return (String) res.getBody().get("access_token");
    }

    /**
     * 카카오 앱 연동 해제 — Admin Key 방식
     * POST https://kapi.kakao.com/v1/user/unlink
     * Authorization: KakaoAK {ADMIN_KEY}
     * Body: target_id_type=user_id&target_id={kakaoUserId}
     */
    private void unlinkKakao(String kakaoUserId) {
        if (kakaoAdminKey == null || kakaoAdminKey.isBlank()) {
            // Admin Key 미설정 시 연동 해제 없이 탈퇴만 진행 (운영 환경에서는 필수 설정)
            return;
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "KakaoAK " + kakaoAdminKey);
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("target_id_type", "user_id");
        body.add("target_id",      kakaoUserId);

        try {
            restTemplate.exchange(
                    KAKAO_UNLINK_URL,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );
        } catch (Exception e) {
            // 연동 해제 실패 시 탈퇴 흐름은 계속 진행 (이미 DB 삭제가 목적)
            // 실패 로그는 운영 모니터링에서 수동 처리
            throw new RuntimeException("카카오 연동 해제 중 오류가 발생했습니다. 탈퇴를 진행할 수 없습니다.", e);
        }
    }

    /** 네이버 재인증 탈퇴: code → access_token 취득 → providerId 검증 → token 삭제로 연동 해제 */
    private void processNaverReauthWithdraw(String code, String state, User user) {
        // access_token 교환 (reauth redirect_uri 사용 — 네이버는 state도 함께 전달)
        String accessToken = exchangeNaverTokenWithReauthUri(code, state);
        OAuthUserInfo info  = parseNaverUserInfo(accessToken);

        // 4. providerId 일치 검증
        if (!user.getProviderId().equals(info.getProviderId())) {
            throw new IllegalArgumentException("재인증된 네이버 계정이 가입 계정과 다릅니다.");
        }

        // 5. 네이버 토큰 삭제 (연동 해제)
        deleteNaverToken(accessToken);
    }

    /** 네이버 토큰 교환 — reauth 전용 redirect_uri는 네이버에서 필수가 아니나 등록값과 일치해야 함 */
    private String exchangeNaverTokenWithReauthUri(String code, String state) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type",    "authorization_code");
        body.add("client_id",     naverClientId);
        body.add("client_secret", naverClientSecret);
        body.add("code",          code);
        body.add("state",         state);

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                NAVER_TOKEN_URL,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<>() {}
        );

        if (res.getBody() == null || !res.getBody().containsKey("access_token")) {
            throw new RuntimeException("네이버 재인증 토큰 발급 실패");
        }
        return (String) res.getBody().get("access_token");
    }

    /**
     * 네이버 토큰 삭제 (연동 해제)
     * GET https://nid.naver.com/oauth2.0/token
     *     ?grant_type=delete&client_id=...&client_secret=...&access_token=...&service_provider=NAVER
     */
    private void deleteNaverToken(String accessToken) {
        String url = NAVER_TOKEN_DELETE_URL
                + "?grant_type=delete"
                + "&client_id=" + naverClientId
                + "&client_secret=" + naverClientSecret
                + "&access_token=" + accessToken
                + "&service_provider=NAVER";

        try {
            restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    HttpEntity.EMPTY,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );
        } catch (Exception e) {
            throw new RuntimeException("네이버 연동 해제 중 오류가 발생했습니다. 탈퇴를 진행할 수 없습니다.", e);
        }
    }

    // ── reauth state 쿠키 유틸 ───────────────────────────────

    /**
     * 재인증 전용 state 쿠키 설정
     * Path를 /api/v1/auth/oauth 로 제한 → 다른 API 경로에는 전송되지 않음
     */
    private void setReauthStateCookie(HttpServletResponse response, String state) {
        response.addHeader("Set-Cookie",
                REAUTH_STATE_COOKIE_NAME + "=" + state
                        + "; Path=/api/v1/auth/oauth"
                        + "; Max-Age=" + STATE_COOKIE_TTL
                        + "; HttpOnly"
                        + "; SameSite=Lax");
    }

    private void clearReauthStateCookie(HttpServletResponse response) {
        response.addHeader("Set-Cookie",
                REAUTH_STATE_COOKIE_NAME + "="
                        + "; Path=/api/v1/auth/oauth"
                        + "; Max-Age=0"
                        + "; HttpOnly"
                        + "; SameSite=Lax");
    }

    private void validateReauthState(HttpServletRequest request, String stateFromUrl) {
        if (request.getCookies() == null) {
            throw new IllegalArgumentException("재인증 state 쿠키가 없습니다. (CSRF 의심)");
        }
        for (Cookie c : request.getCookies()) {
            if (REAUTH_STATE_COOKIE_NAME.equals(c.getName())) {
                if (!c.getValue().equals(stateFromUrl)) {
                    throw new IllegalArgumentException("재인증 state 불일치. (CSRF 의심)");
                }
                return;
            }
        }
        throw new IllegalArgumentException("재인증 state 쿠키를 찾을 수 없습니다.");
    }
}
