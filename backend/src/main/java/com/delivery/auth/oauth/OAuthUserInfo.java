package com.delivery.auth.oauth;

import com.delivery.member.entity.SocialProvider;

import java.util.Map;

/**
 * 간편 로그인 제공자 응답에서 꺼낸 사용자 정보. 제공자 고유 ID와 닉네임만 남긴다 (이메일은 받지 않는다).
 */
public record OAuthUserInfo(SocialProvider provider, String providerUserId, String nickname) {

    /**
     * registrationId(제공자 식별자)에 맞는 attributes 구조에서 고유 ID·닉네임을 꺼낸다.
     * 카카오 {@code id}, {@code kakao_account.profile.nickname} / 네이버 {@code response.id}, {@code response.nickname}
     * / 구글 {@code sub}, {@code name}. 닉네임이 없으면 null(기본값은 회원 가입 시 채운다).
     *
     * @throws IllegalArgumentException 모르는 registrationId이거나 고유 ID가 없을 때
     */
    public static OAuthUserInfo from(String registrationId, Map<String, Object> attributes) {
        return switch (registrationId) {
            case "kakao" -> {
                Map<?, ?> profile = child(child(attributes, "kakao_account"), "profile");
                yield new OAuthUserInfo(SocialProvider.KAKAO, requireId(attributes.get("id")), text(profile.get("nickname")));
            }
            case "naver" -> {
                Map<?, ?> response = child(attributes, "response");
                yield new OAuthUserInfo(SocialProvider.NAVER, requireId(response.get("id")), text(response.get("nickname")));
            }
            case "google" ->
                    new OAuthUserInfo(SocialProvider.GOOGLE, requireId(attributes.get("sub")), text(attributes.get("name")));
            default -> throw new IllegalArgumentException("지원하지 않는 간편 로그인 제공자예요: " + registrationId);
        };
    }

    /** 고유 ID가 없으면 거부한다. String.valueOf(null)은 "null"이 되어 모든 사용자가 한 회원으로 묶인다. */
    private static String requireId(Object id) {
        if (id == null || id.toString().isBlank()) {
            throw new IllegalArgumentException("간편 로그인 응답에 회원 고유 ID가 없어요");
        }
        return id.toString();
    }

    /** 하위 객체. 동의하지 않았거나 응답에 없으면 빈 Map이라 그 아래 값은 null이 된다. */
    private static Map<?, ?> child(Map<?, ?> parent, String key) {
        return parent.get(key) instanceof Map<?, ?> map ? map : Map.of();
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
