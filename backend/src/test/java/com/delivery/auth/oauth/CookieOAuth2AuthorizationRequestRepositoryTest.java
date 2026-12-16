package com.delivery.auth.oauth;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.cookie.AuthCookieProperties;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.global.crypto.CryptoProperties;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 인가 요청 암호화 쿠키 저장소: 저장·조회·변조·삭제, 쿠키 크기(4000자 미만)를 확인한다.
 */
class CookieOAuth2AuthorizationRequestRepositoryTest {

    private static final String COOKIE_NAME = "OAUTH2_AUTH_REQUEST";

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final CryptoProperties cryptoProperties = new CryptoProperties(randomBase64Key(), randomBase64Key());
    private final AuthCookieManager authCookieManager = new AuthCookieManager(
            new JwtProperties(randomBase64Key(), Duration.ofMinutes(30), Duration.ofDays(14)),
            new AuthCookieProperties(false));
    private final CookieOAuth2AuthorizationRequestRepository repository =
            new CookieOAuth2AuthorizationRequestRepository(cryptoProperties, authCookieManager);

    /** 실제 카카오 인가 요청과 같은 크기의 OAuth2AuthorizationRequest를 만든다. */
    private OAuth2AuthorizationRequest kakaoAuthorizationRequest(String state) {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                .clientId("af69c9a15240b9a63fa2c46856b2d0d5")
                .redirectUri("http://localhost:3000/login/oauth2/code/kakao")
                .scopes(Set.of("profile_nickname"))
                .state(state)
                .attributes(Map.of("registration_id", "kakao"))
                .build();
    }

    private Cookie save(OAuth2AuthorizationRequest request) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(request, new MockHttpServletRequest(), response);
        Cookie cookie = response.getCookie(COOKIE_NAME);
        assertThat(cookie).isNotNull();
        return cookie;
    }

    @Test
    void saveThenLoad_withSameCookie_returnsRequestWithSameState() {
        String state = UUID.randomUUID().toString();
        Cookie cookie = save(kakaoAuthorizationRequest(state));

        MockHttpServletRequest loadRequest = new MockHttpServletRequest();
        loadRequest.setCookies(cookie);

        OAuth2AuthorizationRequest loaded = repository.loadAuthorizationRequest(loadRequest);

        assertThat(loaded).isNotNull();
        assertThat(loaded.getState()).isEqualTo(state);
    }

    @Test
    void load_tamperedCookieValue_returnsNull() {
        Cookie cookie = save(kakaoAuthorizationRequest(UUID.randomUUID().toString()));
        // "v1:" 다음, IV(암호화마다 무작위 값)를 담은 base64 구간의 글자 하나를 바꿔
        // AES-GCM 인증 태그 검증이 실패하게 만든다 (끝 문자는 패딩 비트일 수 있어 피한다)
        String original = cookie.getValue();
        int tamperIndex = 10;
        char current = original.charAt(tamperIndex);
        char replacement = current == 'A' ? 'B' : 'A';
        Cookie tampered = new Cookie(COOKIE_NAME,
                original.substring(0, tamperIndex) + replacement + original.substring(tamperIndex + 1));

        MockHttpServletRequest loadRequest = new MockHttpServletRequest();
        loadRequest.setCookies(tampered);

        assertThat(repository.loadAuthorizationRequest(loadRequest)).isNull();
    }

    @Test
    void load_noCookie_returnsNull() {
        assertThat(repository.loadAuthorizationRequest(new MockHttpServletRequest())).isNull();
    }

    @Test
    void remove_returnsLoadedRequest_andDeletesCookie() {
        String state = UUID.randomUUID().toString();
        Cookie cookie = save(kakaoAuthorizationRequest(state));
        MockHttpServletRequest removeRequest = new MockHttpServletRequest();
        removeRequest.setCookies(cookie);
        MockHttpServletResponse removeResponse = new MockHttpServletResponse();

        OAuth2AuthorizationRequest removed = repository.removeAuthorizationRequest(removeRequest, removeResponse);

        assertThat(removed).isNotNull();
        assertThat(removed.getState()).isEqualTo(state);
        assertThat(removeResponse.getCookie(COOKIE_NAME).getMaxAge()).isZero();
    }

    @Test
    void cookieValue_forRealisticKakaoRequest_isUnder4000Characters() {
        Cookie cookie = save(kakaoAuthorizationRequest(UUID.randomUUID().toString()));

        assertThat(cookie.getValue().length()).isLessThan(4000);
    }
}
