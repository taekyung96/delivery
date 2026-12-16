package com.delivery.auth.oauth;

import com.delivery.member.entity.SocialProvider;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 카카오·네이버·구글 응답 Map → OAuthUserInfo 변환과, 닉네임·고유 ID 누락·모르는 제공자 처리를 확인한다.
 */
class OAuthUserInfoTest {

    @Test
    void from_kakao_extractsIdAndNestedNickname() {
        Map<String, Object> attributes = Map.of(
                "id", 12345L,
                "kakao_account", Map.of("profile", Map.of("nickname", "카카오닉네임")));

        OAuthUserInfo info = OAuthUserInfo.from("kakao", attributes);

        assertThat(info.provider()).isEqualTo(SocialProvider.KAKAO);
        assertThat(info.providerUserId()).isEqualTo("12345");
        assertThat(info.nickname()).isEqualTo("카카오닉네임");
    }

    @Test
    void from_kakao_missingKakaoAccount_nicknameIsNull() {
        Map<String, Object> attributes = Map.of("id", 12345L);

        OAuthUserInfo info = OAuthUserInfo.from("kakao", attributes);

        assertThat(info.nickname()).isNull();
    }

    @Test
    void from_kakao_missingProfile_nicknameIsNull() {
        Map<String, Object> attributes = Map.of("id", 12345L, "kakao_account", Map.of());

        OAuthUserInfo info = OAuthUserInfo.from("kakao", attributes);

        assertThat(info.nickname()).isNull();
    }

    @Test
    void from_naver_extractsIdAndNicknameUnderResponse() {
        Map<String, Object> attributes = Map.of(
                "resultcode", "00",
                "message", "success",
                "response", Map.of("id", "naver-abc", "nickname", "네이버별명"));

        OAuthUserInfo info = OAuthUserInfo.from("naver", attributes);

        assertThat(info).isEqualTo(new OAuthUserInfo(SocialProvider.NAVER, "naver-abc", "네이버별명"));
    }

    @Test
    void from_naver_missingResponse_throwsBecauseNoId() {
        assertThatThrownBy(() -> OAuthUserInfo.from("naver", Map.of("resultcode", "024")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void from_google_extractsSubAndName() {
        OAuthUserInfo info = OAuthUserInfo.from("google", Map.of("sub", "1098", "name", "구글이름"));

        assertThat(info).isEqualTo(new OAuthUserInfo(SocialProvider.GOOGLE, "1098", "구글이름"));
    }

    @Test
    void from_unknownRegistrationId_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> OAuthUserInfo.from("unknown", Map.of("id", "1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void from_kakao_missingId_throwsInsteadOfStoringNullString() {
        assertThatThrownBy(() -> OAuthUserInfo.from("kakao", Map.of("kakao_account", Map.of())))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
