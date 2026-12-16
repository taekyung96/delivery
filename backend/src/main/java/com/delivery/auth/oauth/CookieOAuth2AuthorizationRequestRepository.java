package com.delivery.auth.oauth;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.util.CryptoUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Duration;
import java.util.Base64;

/**
 * OAuth2 인가 요청을 세션 대신 암호화 쿠키에 보관한다 (ADR 0018). WAS 어디로 콜백이 와도 검증할 수 있다.
 */
@Component
@RequiredArgsConstructor
public class CookieOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    static final String COOKIE_NAME = "OAUTH2_AUTH_REQUEST";
    private static final Duration MAX_AGE = Duration.ofMinutes(5);

    private final CryptoProperties cryptoProperties;
    private final AuthCookieManager authCookieManager;

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, COOKIE_NAME);
        if (cookie == null) {
            return null;
        }
        try {
            // AES-GCM 복호화(위변조 검증)를 통과한 값만 역직렬화한다
            String decrypted = CryptoUtils.decrypt(cookie.getValue(), cryptoProperties.encryptSecretKey());
            byte[] bytes = Base64.getDecoder().decode(decrypted);
            try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                Object value = in.readObject();
                return value instanceof OAuth2AuthorizationRequest authorizationRequest ? authorizationRequest : null;
            }
        } catch (Exception e) {
            // 쿠키 없음과 같은 취급: 변조·만료·형식 오류 모두 null로 돌려주고 Spring이 인가 실패로 처리하게 한다
            return null;
        }
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                          HttpServletRequest request, HttpServletResponse response) {
        if (authorizationRequest == null) {
            authCookieManager.addCookie(response, COOKIE_NAME, "", "/", Duration.ZERO);
            return;
        }
        authCookieManager.addCookie(response, COOKIE_NAME, encode(authorizationRequest), "/", MAX_AGE);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
                                                                   HttpServletResponse response) {
        OAuth2AuthorizationRequest authorizationRequest = loadAuthorizationRequest(request);
        authCookieManager.addCookie(response, COOKIE_NAME, "", "/", Duration.ZERO);
        return authorizationRequest;
    }

    private String encode(OAuth2AuthorizationRequest authorizationRequest) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(authorizationRequest);
            }
            String base64 = Base64.getEncoder().encodeToString(bytes.toByteArray());
            return CryptoUtils.encrypt(base64, cryptoProperties.encryptSecretKey());
        } catch (IOException e) {
            throw new IllegalStateException("인가 요청을 직렬화하지 못했어요", e);
        }
    }
}
