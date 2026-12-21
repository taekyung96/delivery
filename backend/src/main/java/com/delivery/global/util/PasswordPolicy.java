package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 비밀번호 조합 규칙 검사 (S4, KISA 기준) + 흔한 비밀번호·이메일 아이디 포함 금지 (A4).
 * 영문 대문자·소문자·숫자·특수문자 중 3종 이상이면 8자 이상, 2종 이상이면 10자 이상이어야 통과한다.
 * 64자·72바이트(UTF-8, BCrypt 한도) 이하, 공백 포함 금지. 한글 등 비ASCII 문자는 길이에는 들어가지만
 * 조합 종류로는 세지 않는다.
 */
public final class PasswordPolicy {

    private static final int MIN_LENGTH_WITH_THREE_CLASSES = 8;
    private static final int MIN_LENGTH_WITH_TWO_CLASSES = 10;
    private static final int THREE_CLASSES = 3;
    private static final int TWO_CLASSES = 2;
    private static final int MAX_LENGTH = 64;
    private static final int MAX_BYTES = 72;
    /** 이메일 @ 앞부분이 이 길이 이상일 때만 "포함 금지" 검사 대상으로 본다 (A4) — 너무 짧으면 흔한 글자 조합과 겹쳐 오탐이 잦다. */
    private static final int MIN_EMAIL_LOCAL_PART_LENGTH = 4;
    private static final String COMMON_PASSWORDS_RESOURCE = "/security/common-passwords.txt";
    private static final Set<String> COMMON_PASSWORDS = loadCommonPasswords();

    private PasswordPolicy() {
    }

    /**
     * 비밀번호가 조합 규칙(S4)·흔한 비밀번호(A4)에 맞는지 검사한다. 맞지 않으면 바로 예외를 던진다.
     *
     * @throws BusinessException PASSWORD_POLICY_VIOLATION — 공백 포함, 길이·바이트 초과, 조합 종류·길이 조건 미달,
     *                            흔한 비밀번호일 때
     */
    public static void validate(String raw) {
        if (raw == null || containsWhitespace(raw)) {
            throw new BusinessException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
        // 이모지·한글처럼 UTF-16 두 코드 유닛을 쓰는 문자가 반으로 잘리지 않도록 코드포인트 수로 길이를 잰다
        int length = raw.codePointCount(0, raw.length());
        int byteLength = raw.getBytes(StandardCharsets.UTF_8).length;
        if (length > MAX_LENGTH || byteLength > MAX_BYTES) {
            throw new BusinessException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
        int classes = countClasses(raw);
        boolean valid = (classes >= THREE_CLASSES && length >= MIN_LENGTH_WITH_THREE_CLASSES)
                || (classes >= TWO_CLASSES && length >= MIN_LENGTH_WITH_TWO_CLASSES);
        if (!valid || COMMON_PASSWORDS.contains(raw.toLowerCase(Locale.ROOT))) {
            throw new BusinessException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
    }

    /**
     * {@link #validate(String)}에 더해 이메일 아이디(앞부분, 4자 이상)를 포함하는지도 검사한다 (A4).
     * 비밀번호 변경·설정처럼 이메일을 아는 상황에서만 쓴다.
     *
     * @param email 비밀번호를 쓰는 회원의 이메일
     */
    public static void validate(String raw, String email) {
        validate(raw);
        if (containsEmailLocalPart(raw, email)) {
            throw new BusinessException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
    }

    private static boolean containsEmailLocalPart(String raw, String email) {
        if (email == null) {
            return false;
        }
        int at = email.indexOf('@');
        String localPart = at >= 0 ? email.substring(0, at) : email;
        if (localPart.length() < MIN_EMAIL_LOCAL_PART_LENGTH) {
            return false;
        }
        return raw.toLowerCase(Locale.ROOT).contains(localPart.toLowerCase(Locale.ROOT));
    }

    /** 클래스패스 리소스에서 흔한 비밀번호 목록을 읽는다. {@code #}으로 시작하는 줄은 주석으로 건너뛴다. */
    private static Set<String> loadCommonPasswords() {
        try (InputStream in = PasswordPolicy.class.getResourceAsStream(COMMON_PASSWORDS_RESOURCE)) {
            if (in == null) {
                return Set.of();
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines()
                        .map(String::trim)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .map(line -> line.toLowerCase(Locale.ROOT))
                        .collect(Collectors.toUnmodifiableSet());
            }
        } catch (IOException e) {
            throw new IllegalStateException("흔한 비밀번호 목록을 불러오지 못했어요", e);
        }
    }

    private static boolean containsWhitespace(String raw) {
        return raw.chars().anyMatch(Character::isWhitespace);
    }

    /** 영문 대문자·소문자·숫자·특수문자(그 외 출력 가능한 공백 아닌 ASCII) 중 몇 종을 포함하는지 센다. */
    private static int countClasses(String raw) {
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= 'A' && c <= 'Z') {
                upper = true;
            } else if (c >= 'a' && c <= 'z') {
                lower = true;
            } else if (c >= '0' && c <= '9') {
                digit = true;
            } else if (c >= '!' && c <= '~') {
                // 출력 가능한 ASCII(0x21~0x7E)에서 영문·숫자를 뺀 나머지 = 특수문자. 한글 등 비ASCII는 어디에도 안 셈
                special = true;
            }
        }
        return (upper ? 1 : 0) + (lower ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
    }
}
