package com.delivery.auth.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;

/**
 * 제공자 토큰을 저장하지 않는 인가된 클라이언트 저장소. 로그인 후 제공자 API를 다시 부르지 않으므로,
 * Boot 기본값(InMemoryOAuth2AuthorizedClientService — 로그인마다 서버 메모리에 쌓임)을 대신한다.
 */
public class NoOpOAuth2AuthorizedClientRepository implements OAuth2AuthorizedClientRepository {

    @Override
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String clientRegistrationId,
                                                                        Authentication principal,
                                                                        HttpServletRequest request) {
        return null;
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient authorizedClient, Authentication principal,
                                      HttpServletRequest request, HttpServletResponse response) {
        // 저장하지 않는다
    }

    @Override
    public void removeAuthorizedClient(String clientRegistrationId, Authentication principal,
                                        HttpServletRequest request, HttpServletResponse response) {
        // 저장한 적이 없으므로 할 일이 없다
    }
}
