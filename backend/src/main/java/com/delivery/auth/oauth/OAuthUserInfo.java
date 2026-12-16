package com.delivery.auth.oauth;

import com.delivery.member.entity.SocialProvider;

import java.util.Map;

/**
 * 간편 로그인 제공자 응답에서 꺼낸 사용자 정보. 제공자 고유 ID와 닉네임만 남긴다 (이메일은 받지 않는다).
 */
public record OAuthUserInfo(SocialProvider provider, String providerUserId, String nickname) {

    /**
     * registrationId(제공자 식별자)에 맞는 attributes 구조에서 고유 ID·닉네임을 꺼낸다.
     *
     * @throws IllegalArgumentException 모르는 registrationId일 때
     */
    public static OAuthUserInfo from(String registrationId, Map<String, Object> attributes) {
        return switch (registrationId) {
            case "kakao" -> fromKakao(attributes);
            // naver, google은 PR ②·③에서 추가한다
            default -> throw new IllegalArgumentException("지원하지 않는 간편 로그인 제공자예요: " + registrationId);
        };
    }

    private static OAuthUserInfo fromKakao(Map<String, Object> attributes) {
        return new OAuthUserInfo(SocialProvider.KAKAO, requireId(attributes.get("id")), extractKakaoNickname(attributes));
    }

    /** 고유 ID가 없으면 거부한다. String.valueOf(null)은 "null"이 되어 모든 사용자가 한 회원으로 묶인다. */
    private static String requireId(Object id) {
        if (id == null || id.toString().isBlank()) {
            throw new IllegalArgumentException("간편 로그인 응답에 회원 고유 ID가 없어요");
        }
        return id.toString();
    }

    /** kakao_account.profile.nickname. 동의하지 않았거나 응답에 없으면 중간 단계가 비어 있어 null을 돌려준다. */
    private static String extractKakaoNickname(Map<String, Object> attributes) {
        Object account = attributes.get("kakao_account");
        if (!(account instanceof Map<?, ?> accountMap)) {
            return null;
        }
        Object profile = accountMap.get("profile");
        if (!(profile instanceof Map<?, ?> profileMap)) {
            return null;
        }
        Object nickname = profileMap.get("nickname");
        return nickname == null ? null : nickname.toString();
    }
}
