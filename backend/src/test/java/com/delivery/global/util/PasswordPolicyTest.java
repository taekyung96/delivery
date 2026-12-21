package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 비밀번호 조합 규칙(S4) 경계값을 모두 확인한다: 3종 이상 8자, 2종 이상 10자, 64자·72바이트 한도, 공백 금지,
 * 한글 등 비ASCII 문자는 조합 종류로 세지 않음.
 */
class PasswordPolicyTest {

    private static void assertValid(String password) {
        assertThatCode(() -> PasswordPolicy.validate(password)).doesNotThrowAnyException();
    }

    private static void assertInvalid(String password) {
        assertThatThrownBy(() -> PasswordPolicy.validate(password))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PASSWORD_POLICY_VIOLATION);
    }

    @Test
    void threeClasses_length7_invalid_length8_valid() {
        // Aa1! 4종(대문자·소문자·숫자·특수문자)이지만 3종 이상 규칙 검증이 목적이라 길이 경계만 바꾼다
        assertInvalid("Aa1!aaa");   // 7자
        assertValid("Aa1!aaaa");    // 8자
    }

    @Test
    void twoClasses_length9_invalid_length10_valid() {
        // 영문 대문자·소문자 2종만
        assertInvalid("Aaaaaaaaa");   // 9자, 2종
        assertValid("Aaaaaaaaaa");    // 10자, 2종
    }

    @Test
    void oneClass_anyLength_invalid() {
        assertInvalid("aaaaaaaaaaaaaaaa"); // 16자, 1종(소문자)뿐이라 2종 이상 규칙도 못 채움
    }

    @Test
    void koreanOnly_doesNotCountAsAnyClass_rejected() {
        // 한글은 어떤 분류에도 속하지 않아 classes=0 — 길이가 아무리 길어도 통과 못 함
        assertInvalid("가나다라마바사아자차");
    }

    @Test
    void koreanMixedWithThreeAsciiClasses_koreanIgnoredButOthersStillCount() {
        // 한글이 섞여 있어도 영문 대문자·소문자·숫자 3종은 그대로 인정돼 8자 이상이면 통과
        assertValid("Aa1가나다라마");
    }

    @Test
    void maxLength64_valid_65_invalid() {
        String base = "Aa1!".repeat(16); // 64자, 4종
        assertValid(base);
        assertInvalid(base + "a"); // 65자
    }

    @Test
    void maxBytes72_koreanPushesOverLimit_rejectedEvenWithinCharLimit() {
        // ASCII 4자(Aa1!, 4바이트) + 한글 23자(69바이트) = 27자(64자 이하)지만 73바이트(72바이트 초과)
        String password = "Aa1!" + "가".repeat(23);
        assertInvalid(password);
    }

    @Test
    void whitespace_rejected() {
        assertInvalid("Aa1! aaaa");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Aa1!aaaa", "Aaaaaaaaaa", "A1gabcdefg"})
    void validCombinations_accepted(String password) {
        assertValid(password);
    }

    @ParameterizedTest
    @ValueSource(strings = {"qwer1234", "QWER1234", "1q2w3e4r", "password1!", "Password1!"})
    void commonPassword_caseInsensitive_rejectedEvenIfCombinationRulesPass(String password) {
        // 조합 규칙(3종 이상 8자 등)은 통과하지만 흔한 비밀번호 목록에 있어 거부돼야 한다 (A4)
        assertInvalid(password);
    }

    @Test
    void commonPassword_notInList_accepted() {
        assertValid("Zx9#kLq8mP"); // 임의의 비흔한 조합
    }

    @Test
    void emailLocalPart_fourCharsOrMore_includedInPassword_rejected() {
        // email의 @ 앞부분(dohwanm)이 4자 이상이면서 비밀번호에 포함돼 거부 (A4)
        assertThatThrownBy(() -> PasswordPolicy.validate("Dohwanm1!", "dohwanm@gmail.com"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PASSWORD_POLICY_VIOLATION);
    }

    @Test
    void emailLocalPart_caseInsensitive_rejected() {
        assertThatThrownBy(() -> PasswordPolicy.validate("secureDOHWANM1!", "Dohwanm@gmail.com"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void emailLocalPart_shorterThanFourChars_notChecked_accepted() {
        // 로컬 파트가 3자("abc")뿐이면 길이 기준(4자 이상) 미달이라 포함 여부를 검사하지 않는다
        assertThatCode(() -> PasswordPolicy.validate("MyAbcSecret1!", "abc@test.com"))
                .doesNotThrowAnyException();
    }

    @Test
    void emailNull_onlyCombinationAndCommonPasswordChecked() {
        assertThatCode(() -> PasswordPolicy.validate("Zx9#kLq8mP", null)).doesNotThrowAnyException();
    }
}
