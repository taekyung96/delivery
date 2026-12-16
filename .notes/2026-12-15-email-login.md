# 사장님·운영자 이메일 로그인 구현 계획

> **에이전트 작업자용:** superpowers:subagent-driven-development로 Task 단위로 구현한다. 단계는 체크박스(`- [ ]`)로 진행 상황을 표시한다.

**목표:** 사장님·운영자가 이메일 + 비밀번호로 로그인하고(JWT Access 30분 + Refresh 14일, HttpOnly 쿠키), 운영자가 API로 사장님 계정을 등록하며, Next.js에 사장님·운영자 로그인 화면과 역할별 접근 제한을 만든다.

**구조:** 백엔드는 `global`(암호화 유틸·공통 엔티티), `member`(회원·운영자 계정·사장님 등록), `auth`(JWT·Refresh 토큰·쿠키·로그인 API) 세 덩어리. JWT는 jjwt로 직접 발급하고, `OncePerRequestFilter`가 쿠키 → `Authorization` 헤더 순으로 읽어 인증한다. CSRF는 Spring Security 7의 `csrf.spa()`(XSRF-TOKEN 쿠키 → `X-XSRF-TOKEN` 헤더). 프론트는 `apiFetch` 한 곳이 CSRF 헤더·401 재발급(한 번만)·로그인 화면 이동을 맡고, 역할별 접근 제한은 `RoleGuardLayout` 한 곳에서 한다.

**기술 스택:** Spring Boot 4.2 / Spring Security 7, jjwt 0.13.0, Hibernate(`@CreationTimestamp`·`@UpdateTimestamp`), BCrypt, Next.js 16.5 App Router, React 19, Tailwind 4

**기준 문서:** ADR 0006(로그인), 0010(암호화), 0015(환경 변수), `.claude/rules/backend.md`(인증·암호화·네이밍), `.claude/rules/frontend.md`(인증·공통화·디자인), `docs/db/schema.md`, 디자인 시스템 Button·TextField 규격

---

## 0. 확정된 결정

| #   | 결정              | 내용                                                                                                                                                                       |
| --- | ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| L1  | JWT 구현          | **jjwt 0.13.0 + 직접 작성한 `JwtAuthenticationFilter`** (국내 현업 방식). HS256, 키는 `JWT_SECRET`(base64, 32바이트)                                                       |
| L2  | CSRF              | **SameSite=Lax + CSRF 토큰** — `csrf.spa()`. 화면은 쓰기 요청 전에 `XSRF-TOKEN` 쿠키가 없으면 `GET /api/auth/csrf`로 받는다                                                |
| L3  | 운영자 계정       | 앱 시작 시 `ADMIN_EMAIL`·`ADMIN_PASSWORD`가 있으면, 같은 이메일 회원이 없을 때만 생성 (V1 결정 D1)                                                                         |
| L4  | 사장님 계정       | 운영자가 `POST /api/admin/owners`로 등록. **API만** 만들고 `docs/api/auth.md`의 curl 예시로 호출. 운영자 화면은 5단계에 시안과 함께                                        |
| L5  | Refresh 쿠키 경로 | **`/api/auth`** (ADR 0006의 `/api/auth/refresh`에서 변경). 로그아웃(`/api/auth/logout`)도 Refresh 토큰을 받아 폐기해야 하기 때문 → ADR 0016                                |
| L6  | 일시 타입         | Entity 일시 필드는 `OffsetDateTime` (V1 결정 D2). `created_at`·`updated_at`은 Hibernate `@CreationTimestamp`·`@UpdateTimestamp`로 채운다                                   |
| L7  | 범위              | ① 공용 기반 ② 이메일 로그인·JWT·운영자 계정·사장님 등록 API ③ 로그인 화면(사장님 `/owner/login`, 운영자 `/admin/login`)·역할별 접근 제한. 손님 간편 로그인은 제외(§부록 A) |

## 1. 사전 준비 — 사용자가 직접 (구현 시작 전)

`backend/.env`는 Claude가 읽거나 쓸 수 없다. 아래 5개를 **사용자가** 추가한다.

```bash
# Git Bash에서 키 3개 생성 (실행할 때마다 다른 값). 각각 다른 값을 쓴다
openssl rand -base64 32
```

```bash
# backend/.env 에 추가
JWT_SECRET=<생성한 값 1>
CRYPTO_ENCRYPT_KEY=<생성한 값 2>
CRYPTO_HMAC_KEY=<생성한 값 3>
ADMIN_EMAIL=<운영자 로그인 이메일>
ADMIN_PASSWORD=<운영자 비밀번호, 8자 이상>
```

- `backend/.env.example`에도 같은 5개 이름을 값 없이 추가한다(사용자).
- **`CRYPTO_ENCRYPT_KEY`·`CRYPTO_HMAC_KEY`는 데이터가 생긴 뒤 바꾸면 기존 이메일을 복호화·검색할 수 없다.** 로컬에서 바꿔야 하면 로컬 DB 스키마를 다시 만든다.
- 키가 비어 있거나 32바이트가 아니면 서버가 시작하지 않는다(의도된 동작).

## 2. 설계 요약

### API

| 메서드·경로              | 권한    | 요청                            | 응답 `data`                  | 쿠키                                                   |
| ------------------------ | ------- | ------------------------------- | ---------------------------- | ------------------------------------------------------ |
| `GET /api/auth/csrf`     | 모두    | —                               | `null`                       | `XSRF-TOKEN` 설정                                      |
| `POST /api/auth/login`   | 모두    | `{email, password}`             | `{memberId, nickname, role}` | `ACCESS_TOKEN`(`/`), `REFRESH_TOKEN`(`/api/auth`) 설정 |
| `POST /api/auth/refresh` | 모두    | `REFRESH_TOKEN` 쿠키            | `{memberId, nickname, role}` | 두 토큰 새로 설정(로테이션)                            |
| `POST /api/auth/logout`  | 모두    | `REFRESH_TOKEN` 쿠키(없어도 됨) | `null`                       | 두 토큰 삭제                                           |
| `GET /api/auth/me`       | 로그인  | —                               | `{memberId, nickname, role}` | —                                                      |
| `POST /api/admin/owners` | `ADMIN` | `{email, password, nickname}`   | `{memberId, nickname}`       | —                                                      |

- 쓰기 요청(POST 등)은 모두 `X-XSRF-TOKEN` 헤더가 필요하다. 없으면 403.
- 오류 코드: `LOGIN_FAILED`(401), `INVALID_REFRESH_TOKEN`(401), `UNAUTHORIZED`(401), `FORBIDDEN`(403), `DUPLICATE_EMAIL`(409), `INVALID_INPUT`(400).

### Refresh 토큰 재발급 규칙 (ADR 0006)

1. 쿠키의 Refresh 토큰 원문 → SHA-256 해시로 `refresh_token` 조회. 없으면 `INVALID_REFRESH_TOKEN`.
2. `UPDATE ... SET is_revoked = true WHERE id = ? AND is_revoked = false` — 바뀐 행이 0이면 **이미 쓴 토큰의 재사용**(탈취 의심) → 그 회원의 Refresh 토큰을 모두 폐기하고 `INVALID_REFRESH_TOKEN`. 폐기는 예외가 나도 커밋되게 `noRollbackFor`.
3. 만료됐으면 `INVALID_REFRESH_TOKEN`.
4. 새 Access + 새 Refresh 발급.

WAS가 여러 대여도 2번의 조건부 UPDATE가 DB에서 한 번만 성공하므로 동시 재발급이 막힌다. 프론트는 재발급 요청을 한 번만 보내도록 묶는다(같은 토큰을 두 번 보내면 2번에 걸려 로그아웃된다).

### 파일 구조

| 파일                                                                                                     | 작업      | 역할                                                                                      |
| -------------------------------------------------------------------------------------------------------- | --------- | ----------------------------------------------------------------------------------------- |
| `backend/build.gradle`                                                                                   | 수정      | jjwt 의존성                                                                               |
| `backend/src/main/resources/application.yml`, `application-local.yml`                                    | 수정      | `jwt`·`crypto`·`admin`·`auth.cookie` 설정                                                 |
| `backend/src/main/java/com/delivery/DeliveryApplication.java`                                            | 수정      | `@ConfigurationPropertiesScan`                                                            |
| `.../global/util/CryptoUtils.java`, `EmailUtils.java`                                                    | 새로      | AES-256-GCM·HMAC·SHA-256, 이메일 정규화                                                   |
| `.../global/crypto/CryptoProperties.java`, `EncryptConverter.java`                                       | 새로      | 암호화 키 설정, JPA 암호화 컨버터                                                         |
| `.../global/entity/BaseTimeEntity.java`                                                                  | 새로      | `created_at`·`updated_at` 공통                                                            |
| `.../global/config/ClockConfig.java`                                                                     | 새로      | `Clock` 빈 (시간 의존 코드 테스트용)                                                      |
| `.../global/config/SecurityConfig.java`                                                                  | 수정      | CSRF·JWT 필터·권한·401/403·`PasswordEncoder`                                              |
| `.../global/exception/ErrorCode.java`                                                                    | 수정      | 오류 코드 3개 추가                                                                        |
| `.../member/entity/MemberRole.java`, `MemberEntity.java`                                                 | 새로      | 역할 enum, 회원                                                                           |
| `.../member/repository/MemberRepository.java`                                                            | 새로      |                                                                                           |
| `.../member/service/MemberService.java`, `impl/MemberServiceImpl.java`                                   | 새로      | 사장님 등록·운영자 생성·로그인용 조회                                                     |
| `.../member/vo/*.java`                                                                                   | 새로      | `OwnerRegisterRequestVo`·`OwnerRegisterResponseVo`·`MemberCredentialVo`·`MemberSummaryVo` |
| `.../member/initializer/AdminAccountProperties.java`, `AdminAccountInitializer.java`                     | 새로      | 운영자 계정 자동 생성                                                                     |
| `.../member/controller/MemberAdminApiController.java`                                                    | 새로      | `POST /api/admin/owners`                                                                  |
| `.../auth/jwt/JwtProperties.java`, `JwtProvider.java`, `AuthMember.java`, `JwtAuthenticationFilter.java` | 새로      | JWT 발급·검증·필터                                                                        |
| `.../auth/cookie/AuthCookieProperties.java`, `AuthCookieManager.java`                                    | 새로      | 토큰 쿠키                                                                                 |
| `.../auth/entity/RefreshTokenEntity.java`, `auth/repository/RefreshTokenRepository.java`                 | 새로      | Refresh 토큰                                                                              |
| `.../auth/service/AuthService.java`, `impl/AuthServiceImpl.java`                                         | 새로      | 로그인·재발급·로그아웃                                                                    |
| `.../auth/vo/AuthLoginRequestVo.java`, `AuthMemberResponseVo.java`, `AuthTokens.java`                    | 새로      |                                                                                           |
| `.../auth/controller/AuthApiController.java`                                                             | 새로      | `/api/auth/**`                                                                            |
| 테스트 `global/util/CryptoUtilsTest`, `EmailUtilsTest`, `auth/jwt/JwtProviderTest`                       | 새로      | 단위                                                                                      |
| 테스트 `member/MemberServiceIntegrationTest`, `auth/AuthFlowIntegrationTest`                             | 새로      | 통합                                                                                      |
| 테스트 `health/controller/HealthApiControllerTest`                                                       | 수정      | `SecurityConfig` 의존성 대역                                                              |
| `frontend/types/auth.ts`, `lib/constants/authRoutes.ts`, `lib/api/auth.ts`                               | 새로      |                                                                                           |
| `frontend/lib/api/client.ts`                                                                             | 수정      | CSRF·재발급·로그인 이동                                                                   |
| `frontend/components/common/Button.tsx`, `TextField.tsx`                                                 | 새로      | 디자인 시스템 컴포넌트                                                                    |
| `frontend/hooks/useAuth.ts`                                                                              | 새로      |                                                                                           |
| `frontend/components/layout/RoleGuardLayout.tsx`, `AccountBar.tsx`, `EmailLoginForm.tsx`                 | 새로      | 역할 화면 공용                                                                            |
| `frontend/app/owner/login/page.tsx`, `app/admin/login/page.tsx`                                          | 새로      | 로그인 화면                                                                               |
| `frontend/app/owner/(main)/layout.tsx`·`page.tsx`, `app/admin/(main)/layout.tsx`·`page.tsx`              | 이동·새로 | 보호 영역 (라우트 그룹은 URL에 영향 없음)                                                 |
| `docs/adr/0016-email-login-jwt-csrf.md`                                                                  | 새로      | L1·L2·L4·L5                                                                               |
| `docs/adr/0006-login-jwt-social.md`                                                                      | 수정      | 상태만 "일부 대체됨 (→ 0016)"                                                             |
| `.claude/rules/backend.md`, `frontend.md`                                                                | 수정      | 인증·암호화 규칙 갱신                                                                     |
| `docs/api/auth.md`                                                                                       | 새로      | API 명세 + 사장님 등록 curl                                                               |
| `.notes/2026-12-15-handoff.md`                                                                           | 수정      | 진행 상황                                                                                 |

## 3. 작업 공통 주의

- 브랜치 `feat/email-login`(이미 생성). push·PR은 컨트롤러(메인 세션)가 한다.
- 모든 파일 들여쓰기 스페이스 4칸. 주석은 한국어로 역할만.
- 커밋 메시지 `타입(범위): 요약`, **AI 서명·트레일러 금지**.
- `.env*` 파일은 읽지도 쓰지도 않는다.
- 로그에 비밀번호·토큰·이메일 원문을 남기지 않는다.
- 백엔드 명령은 `backend/`에서: 단위 `./gradlew build`, 통합 `./gradlew integrationTest`(DB: 프로젝트 루트에서 `wsl.exe -e sh -lc "docker compose --env-file backend/.env up -d"`).
- 프론트 명령은 `frontend/`에서: `npm run build && npm run lint`.
- Spring Boot 4 패키지: `@WebMvcTest`·`@AutoConfigureMockMvc`는 `org.springframework.boot.webmvc.test.autoconfigure`, `@MockitoBean`은 `org.springframework.test.context.bean.override.mockito`. Jackson은 3(`tools.jackson`).

---

### Task 1: 의존성·설정·암호화 유틸 (단위 테스트)

**Files:**

- Modify: `backend/build.gradle`, `backend/src/main/resources/application.yml`, `backend/src/main/resources/application-local.yml`, `backend/src/main/java/com/delivery/DeliveryApplication.java`
- Create: `backend/src/main/java/com/delivery/global/util/CryptoUtils.java`, `EmailUtils.java`
- Create: `backend/src/main/java/com/delivery/global/crypto/CryptoProperties.java`, `EncryptConverter.java`
- Create: `backend/src/main/java/com/delivery/global/config/ClockConfig.java`
- Test: `backend/src/test/java/com/delivery/global/util/CryptoUtilsTest.java`, `EmailUtilsTest.java`

- [ ] **Step 1: jjwt 의존성 추가** — `build.gradle`의 `dependencies`에서 `spring-boot-starter-validation` 줄 아래에 추가

```groovy
    implementation "io.jsonwebtoken:jjwt-api:0.13.0"
    runtimeOnly "io.jsonwebtoken:jjwt-impl:0.13.0"
    runtimeOnly "io.jsonwebtoken:jjwt-jackson:0.13.0"
```

> jjwt-jackson은 Jackson 2(`com.fasterxml`)를 쓴다. Spring Boot 4의 Jackson 3(`tools.jackson`)과 패키지가 달라 함께 있어도 된다. 의존성 충돌로 빌드가 실패하면 `jjwt-jackson` 대신 `jjwt-gson:0.13.0`으로 바꾸고 보고한다.

- [ ] **Step 2: 실패하는 테스트 작성**

`backend/src/test/java/com/delivery/global/util/CryptoUtilsTest.java`

```java
package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * AES-256-GCM 암호화·복호화, HMAC·SHA-256 해시, 키 검증을 확인한다.
 */
class CryptoUtilsTest {

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final SecretKey key = CryptoUtils.aesKey(randomBase64Key());

    @Test
    void encrypt_thenDecrypt_returnsOriginal() {
        String encrypted = CryptoUtils.encrypt("owner@test.com", key);

        assertThat(encrypted).startsWith("v1:").doesNotContain("owner");
        assertThat(CryptoUtils.decrypt(encrypted, key)).isEqualTo("owner@test.com");
    }

    @Test
    void encrypt_samePlainText_differentCipherText() {
        assertThat(CryptoUtils.encrypt("same", key)).isNotEqualTo(CryptoUtils.encrypt("same", key));
    }

    @Test
    void decrypt_withOtherKey_fails() {
        String encrypted = CryptoUtils.encrypt("secret", key);
        SecretKey otherKey = CryptoUtils.aesKey(randomBase64Key());

        assertThatThrownBy(() -> CryptoUtils.decrypt(encrypted, otherKey))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decrypt_unknownVersion_rejected() {
        assertThatThrownBy(() -> CryptoUtils.decrypt("v9:abcd", key))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hmac_sameInput_sameHex64() {
        byte[] hmacKey = CryptoUtils.decodeKey(randomBase64Key());

        String first = CryptoUtils.hmac("owner@test.com", hmacKey);

        assertThat(first).hasSize(64).matches("[0-9a-f]+");
        assertThat(CryptoUtils.hmac("owner@test.com", hmacKey)).isEqualTo(first);
        assertThat(CryptoUtils.hmac("other@test.com", hmacKey)).isNotEqualTo(first);
    }

    @Test
    void sha256Hex_returnsHex64() {
        assertThat(CryptoUtils.sha256Hex("token")).hasSize(64).matches("[0-9a-f]+");
    }

    @Test
    void decodeKey_wrongLengthOrBlank_rejected() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> CryptoUtils.decodeKey(shortKey)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> CryptoUtils.decodeKey("")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> CryptoUtils.decodeKey(null)).isInstanceOf(IllegalStateException.class);
    }
}
```

`backend/src/test/java/com/delivery/global/util/EmailUtilsTest.java`

```java
package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 이메일 정규화(앞뒤 공백 제거 + 소문자)를 확인한다.
 */
class EmailUtilsTest {

    @Test
    void normalize_trimsAndLowercases() {
        assertThat(EmailUtils.normalize("  Owner@Test.COM ")).isEqualTo("owner@test.com");
    }
}
```

- [ ] **Step 3: 실패 확인** — `cd backend && ./gradlew test --tests "com.delivery.global.util.*"` → 컴파일 실패(클래스 없음)

- [ ] **Step 4: 구현**

`backend/src/main/java/com/delivery/global/util/CryptoUtils.java`

```java
package com.delivery.global.util;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 개인정보 암호화(AES-256-GCM)와 해시(HMAC-SHA256, SHA-256) 유틸 (ADR 0010).
 * 키는 호출하는 쪽이 넘긴다. 키 설정은 {@code CryptoProperties}가 읽는다.
 */
public final class CryptoUtils {

    /** 암호문 앞에 붙는 키 버전. 키를 교체하면 v2로 구분한다. */
    private static final String VERSION_PREFIX = "v1:";
    private static final String CIPHER_ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BIT = 128;
    private static final int KEY_LENGTH = 32;
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private CryptoUtils() {
    }

    /**
     * base64 키 문자열을 32바이트로 풀고 길이를 검증한다.
     *
     * @throws IllegalStateException 키가 없거나 32바이트가 아닐 때
     */
    public static byte[] decodeKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException("암호화 키가 설정되지 않았어요");
        }
        byte[] bytes = Base64.getDecoder().decode(base64Key);
        if (bytes.length != KEY_LENGTH) {
            throw new IllegalStateException("암호화 키는 base64로 인코딩한 32바이트여야 해요");
        }
        return bytes;
    }

    /** base64 키 문자열로 AES 키를 만든다. */
    public static SecretKey aesKey(String base64Key) {
        return new SecretKeySpec(decodeKey(base64Key), "AES");
    }

    /**
     * 암호화한다. 매번 무작위 IV를 써서 같은 값도 다른 암호문이 된다.
     *
     * @return {@code v1:} + base64(IV + 암호문)
     */
    public static String encrypt(String plainText, SecretKey key) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("암호화에 실패했어요", e);
        }
    }

    /**
     * 복호화한다.
     *
     * @throws IllegalArgumentException 지원하지 않는 버전일 때
     * @throws IllegalStateException    키가 다르거나 암호문이 변조됐을 때
     */
    public static String decrypt(String cipherText, SecretKey key) {
        if (!cipherText.startsWith(VERSION_PREFIX)) {
            throw new IllegalArgumentException("지원하지 않는 암호문 형식이에요");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(cipherText.substring(VERSION_PREFIX.length()));
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BIT, payload, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("복호화에 실패했어요", e);
        }
    }

    /** 검색용 HMAC-SHA256 해시(16진수 64자). 암호화 키와 다른 키를 쓴다. */
    public static String hmac(String value, byte[] key) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("해시 생성에 실패했어요", e);
        }
    }

    /** SHA-256 해시(16진수 64자). Refresh 토큰처럼 충분히 무작위인 값을 저장할 때 쓴다. */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("해시 생성에 실패했어요", e);
        }
    }
}
```

`backend/src/main/java/com/delivery/global/util/EmailUtils.java`

```java
package com.delivery.global.util;

import java.util.Locale;

/**
 * 이메일 관련 유틸.
 */
public final class EmailUtils {

    private EmailUtils() {
    }

    /** 해시 전 정규화. 안 하면 A@test.com과 a@test.com이 다른 회원이 된다 (ADR 0010). */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
```

`backend/src/main/java/com/delivery/global/crypto/CryptoProperties.java`

```java
package com.delivery.global.crypto;

import com.delivery.global.util.CryptoUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;

/**
 * 암호화·HMAC 키 설정 (환경 변수 CRYPTO_ENCRYPT_KEY, CRYPTO_HMAC_KEY).
 * 키가 없거나 32바이트가 아니면 시작할 때 실패한다.
 */
@ConfigurationProperties(prefix = "crypto")
public record CryptoProperties(String encryptKey, String hmacKey) {

    public CryptoProperties {
        CryptoUtils.decodeKey(encryptKey);
        CryptoUtils.decodeKey(hmacKey);
    }

    public SecretKey encryptSecretKey() {
        return CryptoUtils.aesKey(encryptKey);
    }

    public byte[] hmacKeyBytes() {
        return CryptoUtils.decodeKey(hmacKey);
    }
}
```

`backend/src/main/java/com/delivery/global/crypto/EncryptConverter.java`

```java
package com.delivery.global.crypto;

import com.delivery.global.util.CryptoUtils;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

/**
 * 개인정보 컬럼(~_enc)을 저장할 때 암호화하고 읽을 때 복호화하는 JPA 컨버터 (ADR 0010).
 * 사용: {@code @Convert(converter = EncryptConverter.class)}
 */
@Component
@Converter
public class EncryptConverter implements AttributeConverter<String, String> {

    private final SecretKey key;

    public EncryptConverter(CryptoProperties cryptoProperties) {
        this.key = cryptoProperties.encryptSecretKey();
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute == null ? null : CryptoUtils.encrypt(attribute, key);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CryptoUtils.decrypt(dbData, key);
    }
}
```

`backend/src/main/java/com/delivery/global/config/ClockConfig.java`

```java
package com.delivery.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 현재 시각을 주입받아 쓰게 하는 Clock 빈. 테스트에서 시각을 고정할 수 있다.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
```

`DeliveryApplication.java` — `@SpringBootApplication` 아래에 `@ConfigurationPropertiesScan` 추가 (import `org.springframework.boot.context.properties.ConfigurationPropertiesScan`).

`application.yml` 끝에 추가

```yaml
jwt:
    secret: ${JWT_SECRET}
    access-token-ttl: 30m
    refresh-token-ttl: 14d

crypto:
    encrypt-key: ${CRYPTO_ENCRYPT_KEY}
    hmac-key: ${CRYPTO_HMAC_KEY}

# 운영자 계정 자동 생성 (비어 있으면 만들지 않는다)
admin:
    email: ${ADMIN_EMAIL:}
    password: ${ADMIN_PASSWORD:}

auth:
    cookie:
        secure: true
```

`application-local.yml` 끝에 추가

```yaml
# 로컬은 http라 Secure 쿠키를 끈다
auth:
    cookie:
        secure: false
```

- [ ] **Step 5: 통과 확인** — `./gradlew test --tests "com.delivery.global.util.*"` → PASS (8개). `./gradlew build`는 Task 2에서 `SecurityConfig` 의존성이 바뀌기 전이므로 이 시점에 통과해야 한다.

- [ ] **Step 6: 커밋** — `git add backend && git commit -m "feat(global): 암호화 유틸·JPA 암호화 컨버터·jjwt 의존성과 인증 설정"`

---

### Task 2: 회원 도메인·운영자 계정 (통합 테스트)

**Files:**

- Create: `global/entity/BaseTimeEntity.java`, `member/entity/MemberRole.java`, `member/entity/MemberEntity.java`, `member/repository/MemberRepository.java`, `member/vo/OwnerRegisterRequestVo.java`, `member/vo/OwnerRegisterResponseVo.java`, `member/vo/MemberCredentialVo.java`, `member/vo/MemberSummaryVo.java`, `member/service/MemberService.java`, `member/service/impl/MemberServiceImpl.java`, `member/initializer/AdminAccountProperties.java`, `member/initializer/AdminAccountInitializer.java` (모두 `backend/src/main/java/com/delivery/` 아래)
- Modify: `global/exception/ErrorCode.java`, `global/config/SecurityConfig.java`(`PasswordEncoder` 빈만 추가)
- Test: `backend/src/test/java/com/delivery/member/MemberServiceIntegrationTest.java`

- [ ] **Step 1: 실패하는 테스트 작성**

```java
package com.delivery.member;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.member.entity.MemberRole;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import com.delivery.support.TestTags;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 사장님 등록·운영자 생성·로그인용 조회를 실제 DB로 확인한다. 데이터는 트랜잭션 롤백으로 지운다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
@Transactional
class MemberServiceIntegrationTest {

    @Autowired
    private MemberService memberService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static String uniqueEmail() {
        return "owner-" + UUID.randomUUID() + "@test.com";
    }

    @Test
    void registerOwner_storesEncryptedEmailHashAndBcrypt() {
        String email = uniqueEmail();

        OwnerRegisterResponseVo response = memberService.registerOwner(
                new OwnerRegisterRequestVo(email, "password123", "테스트 사장님"));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT email_enc, email_hash, password, role FROM member WHERE id = ?", response.memberId());
        assertThat((String) row.get("email_enc")).startsWith("v1:").doesNotContain("owner-");
        assertThat((String) row.get("email_hash")).hasSize(64);
        assertThat(passwordEncoder.matches("password123", (String) row.get("password"))).isTrue();
        assertThat(row.get("role")).isEqualTo("OWNER");
        assertThat(response.nickname()).isEqualTo("테스트 사장님");
    }

    @Test
    void registerOwner_sameEmailIgnoringCaseAndSpaces_rejected() {
        String email = uniqueEmail();
        memberService.registerOwner(new OwnerRegisterRequestVo(email, "password123", "사장님1"));

        assertThatThrownBy(() -> memberService.registerOwner(
                new OwnerRegisterRequestVo("  " + email.toUpperCase() + " ", "password123", "사장님2")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void findCredentialByEmail_normalizesEmail() {
        String email = uniqueEmail();
        OwnerRegisterResponseVo response = memberService.registerOwner(
                new OwnerRegisterRequestVo(email, "password123", "사장님"));

        MemberCredentialVo credential = memberService.findCredentialByEmail(" " + email.toUpperCase()).orElseThrow();

        assertThat(credential.memberId()).isEqualTo(response.memberId());
        assertThat(credential.role()).isEqualTo(MemberRole.OWNER);
        assertThat(passwordEncoder.matches("password123", credential.encodedPassword())).isTrue();
    }

    @Test
    void createAdminIfAbsent_createsOnce() {
        String email = "admin-" + UUID.randomUUID() + "@test.com";

        memberService.createAdminIfAbsent(email, "adminpass123");
        memberService.createAdminIfAbsent(email, "adminpass123");

        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM member WHERE role = 'ADMIN' AND email_hash = (SELECT email_hash FROM member WHERE id = ?)",
                Long.class, memberService.findCredentialByEmail(email).orElseThrow().memberId());
        assertThat(count).isEqualTo(1L);
        assertThat(memberService.findCredentialByEmail(email).orElseThrow().role()).isEqualTo(MemberRole.ADMIN);
    }
}
```

- [ ] **Step 2: 실패 확인** — `./gradlew integrationTest --tests "com.delivery.member.*"` → 컴파일 실패

- [ ] **Step 3: 구현**

`ErrorCode.java` — `FORBIDDEN` 아래에 추가

```java
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호를 확인해 주세요"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "다시 로그인해 주세요"),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 등록된 이메일이에요"),
```

`SecurityConfig.java` — 클래스 안에 빈 추가 (import `org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder`, `org.springframework.security.crypto.password.PasswordEncoder`)

```java
    /** 사장님·운영자 비밀번호 단방향 암호화. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
```

`global/entity/BaseTimeEntity.java`

```java
package com.delivery.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;

/**
 * 모든 테이블의 created_at·updated_at. DB 트리거가 없어 Hibernate가 채운다.
 * JPQL 일괄 UPDATE는 이 값을 갱신하지 않으므로 쿼리에서 직접 넣는다.
 */
@Getter
@MappedSuperclass
public abstract class BaseTimeEntity {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
```

`member/entity/MemberRole.java`

```java
package com.delivery.member.entity;

/**
 * 회원 역할. 라벨은 /api/codes로 화면에 내려준다 (ADR 0005).
 */
public enum MemberRole {
    CUSTOMER("손님"),
    OWNER("사장님"),
    ADMIN("운영자");

    private final String label;

    MemberRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
```

`member/entity/MemberEntity.java`

```java
package com.delivery.member.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원. 손님은 간편 로그인, 사장님·운영자는 이메일 + 비밀번호로 로그인한다.
 */
@Entity
@Table(name = "member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "email_enc")
    private String email;

    @Column(name = "email_hash", length = 64)
    private String emailHash;

    @Column(name = "password", length = 100)
    private String password;

    @Column(name = "nickname", nullable = false, length = 50)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private MemberRole role;

    private MemberEntity(String email, String emailHash, String password, String nickname, MemberRole role) {
        this.email = email;
        this.emailHash = emailHash;
        this.password = password;
        this.nickname = nickname;
        this.role = role;
    }

    /**
     * 이메일 로그인 회원(사장님·운영자)을 만든다.
     *
     * @param emailHash       정규화한 이메일의 HMAC
     * @param encodedPassword BCrypt 해시
     */
    public static MemberEntity createEmailMember(String email, String emailHash, String encodedPassword,
                                                 String nickname, MemberRole role) {
        if (role == MemberRole.CUSTOMER) {
            throw new IllegalArgumentException("손님은 간편 로그인으로만 가입해요");
        }
        return new MemberEntity(email, emailHash, encodedPassword, nickname, role);
    }
}
```

`member/repository/MemberRepository.java`

```java
package com.delivery.member.repository;

import com.delivery.member.entity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 회원 저장·조회.
 */
public interface MemberRepository extends JpaRepository<MemberEntity, Long> {

    Optional<MemberEntity> findByEmailHash(String emailHash);

    boolean existsByEmailHash(String emailHash);
}
```

`member/vo/OwnerRegisterRequestVo.java`

```java
package com.delivery.member.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 운영자의 사장님 계정 등록 요청.
 *
 * @param password 초기 비밀번호 (8~64자)
 */
public record OwnerRegisterRequestVo(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 50) String nickname) {
}
```

`member/vo/OwnerRegisterResponseVo.java`

```java
package com.delivery.member.vo;

/**
 * 사장님 계정 등록 결과.
 */
public record OwnerRegisterResponseVo(Long memberId, String nickname) {
}
```

`member/vo/MemberCredentialVo.java`

```java
package com.delivery.member.vo;

import com.delivery.member.entity.MemberRole;

/**
 * 로그인 검증용 회원 정보. auth 도메인에만 넘기고 API 응답으로 내보내지 않는다.
 *
 * @param encodedPassword BCrypt 해시
 */
public record MemberCredentialVo(Long memberId, String encodedPassword, MemberRole role) {
}
```

`member/vo/MemberSummaryVo.java`

```java
package com.delivery.member.vo;

import com.delivery.member.entity.MemberRole;

/**
 * 다른 도메인에 넘기는 회원 요약 정보.
 */
public record MemberSummaryVo(Long memberId, String nickname, MemberRole role) {
}
```

`member/service/MemberService.java`

```java
package com.delivery.member.service;

import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;

import java.util.Optional;

/**
 * 회원 등록·조회.
 */
public interface MemberService {

    /** 사장님 계정을 등록한다. 같은 이메일(대소문자·공백 무시)이 있으면 DUPLICATE_EMAIL. */
    OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request);

    /** 같은 이메일 회원이 없을 때만 운영자 계정을 만든다. */
    void createAdminIfAbsent(String email, String rawPassword);

    /** 비밀번호가 있는(이메일 로그인) 회원의 로그인 검증 정보. */
    Optional<MemberCredentialVo> findCredentialByEmail(String email);

    /** 회원 요약 정보. 없으면 UNAUTHORIZED. */
    MemberSummaryVo getSummary(Long memberId);
}
```

`member/service/impl/MemberServiceImpl.java`

```java
package com.delivery.member.service.impl;

import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.EmailUtils;
import com.delivery.member.entity.MemberEntity;
import com.delivery.member.entity.MemberRole;
import com.delivery.member.repository.MemberRepository;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 회원 등록·조회 구현.
 */
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private static final String ADMIN_NICKNAME = "운영자";

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final CryptoProperties cryptoProperties;

    @Override
    @Transactional
    public OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request) {
        String emailHash = hashEmail(request.email());
        if (memberRepository.existsByEmailHash(emailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        MemberEntity owner = MemberEntity.createEmailMember(request.email().trim(), emailHash,
                passwordEncoder.encode(request.password()), request.nickname(), MemberRole.OWNER);
        MemberEntity saved = memberRepository.save(owner);
        return new OwnerRegisterResponseVo(saved.getId(), saved.getNickname());
    }

    @Override
    @Transactional
    public void createAdminIfAbsent(String email, String rawPassword) {
        String emailHash = hashEmail(email);
        if (memberRepository.existsByEmailHash(emailHash)) {
            return;
        }
        memberRepository.save(MemberEntity.createEmailMember(email.trim(), emailHash,
                passwordEncoder.encode(rawPassword), ADMIN_NICKNAME, MemberRole.ADMIN));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberCredentialVo> findCredentialByEmail(String email) {
        return memberRepository.findByEmailHash(hashEmail(email))
                .filter(member -> member.getPassword() != null)
                .map(member -> new MemberCredentialVo(member.getId(), member.getPassword(), member.getRole()));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberSummaryVo getSummary(Long memberId) {
        MemberEntity member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return new MemberSummaryVo(member.getId(), member.getNickname(), member.getRole());
    }

    private String hashEmail(String email) {
        return CryptoUtils.hmac(EmailUtils.normalize(email), cryptoProperties.hmacKeyBytes());
    }
}
```

`member/initializer/AdminAccountProperties.java`

```java
package com.delivery.member.initializer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 운영자 계정 자동 생성 설정 (환경 변수 ADMIN_EMAIL, ADMIN_PASSWORD).
 */
@ConfigurationProperties(prefix = "admin")
public record AdminAccountProperties(String email, String password) {

    public boolean isConfigured() {
        return email != null && !email.isBlank() && password != null && !password.isBlank();
    }
}
```

`member/initializer/AdminAccountInitializer.java`

```java
package com.delivery.member.initializer;

import com.delivery.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 앱 시작 시 운영자 계정이 없으면 만든다. 운영자는 회원가입으로 만들지 않는다 (ADR 0004).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private final AdminAccountProperties adminAccountProperties;
    private final MemberService memberService;

    @Override
    public void run(ApplicationArguments args) {
        if (!adminAccountProperties.isConfigured()) {
            log.warn("ADMIN_EMAIL·ADMIN_PASSWORD가 없어 운영자 계정을 만들지 않았어요");
            return;
        }
        memberService.createAdminIfAbsent(adminAccountProperties.email(), adminAccountProperties.password());
    }
}
```

- [ ] **Step 4: 통과 확인** — `./gradlew build integrationTest` → 단위·통합 모두 PASS. `ddl-auto: validate`가 `MemberEntity`를 검증하므로 `DeliveryApplicationTests`도 통과해야 한다. `timestamptz`·`text` 타입 불일치로 실패하면 오류 전문과 함께 보고한다.

- [ ] **Step 5: 커밋** — `git commit -m "feat(member): 회원 엔티티·사장님 등록·운영자 계정 자동 생성"`

---

### Task 3: JWT·Refresh 토큰·인증 서비스 (단위 테스트)

**Files:**

- Create (`backend/src/main/java/com/delivery/auth/` 아래): `jwt/JwtProperties.java`, `jwt/AuthMember.java`, `jwt/JwtProvider.java`, `entity/RefreshTokenEntity.java`, `repository/RefreshTokenRepository.java`, `vo/AuthLoginRequestVo.java`, `vo/AuthMemberResponseVo.java`, `vo/AuthTokens.java`, `service/AuthService.java`, `service/impl/AuthServiceImpl.java`
- Test: `backend/src/test/java/com/delivery/auth/jwt/JwtProviderTest.java`

- [ ] **Step 1: 실패하는 테스트 작성**

```java
package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Access 토큰 발급·검증: 정상, 만료, 다른 키, 형식 오류.
 */
class JwtProviderTest {

    private static String randomSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final String secret = randomSecret();
    private final JwtProperties properties = new JwtProperties(secret, Duration.ofMinutes(30), Duration.ofDays(14));

    @Test
    void createThenParse_returnsMember() {
        JwtProvider provider = new JwtProvider(properties, Clock.systemUTC());

        String token = provider.createAccessToken(7L, MemberRole.OWNER);

        assertThat(provider.parse(token)).contains(new AuthMember(7L, MemberRole.OWNER));
    }

    @Test
    void parse_expiredToken_empty() {
        Clock anHourAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);
        String token = new JwtProvider(properties, anHourAgo).createAccessToken(7L, MemberRole.OWNER);

        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse(token)).isEmpty();
    }

    @Test
    void parse_signedWithOtherKey_empty() {
        JwtProperties otherProperties = new JwtProperties(randomSecret(), Duration.ofMinutes(30), Duration.ofDays(14));
        String token = new JwtProvider(otherProperties, Clock.systemUTC()).createAccessToken(7L, MemberRole.ADMIN);

        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse(token)).isEmpty();
    }

    @Test
    void parse_malformed_empty() {
        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse("not-a-jwt")).isEmpty();
    }
}
```

- [ ] **Step 2: 실패 확인** — `./gradlew test --tests "com.delivery.auth.jwt.*"` → 컴파일 실패

- [ ] **Step 3: 구현**

`auth/jwt/JwtProperties.java`

```java
package com.delivery.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * JWT 설정. secret은 환경 변수 JWT_SECRET(base64, 32바이트 이상).
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {

    /** 로그·오류 보고에 서명 키가 찍히지 않게 가린다. */
    @Override
    public String toString() {
        return "JwtProperties[secret=****, accessTokenTtl=" + accessTokenTtl + ", refreshTokenTtl=" + refreshTokenTtl + "]";
    }
}
```

`auth/jwt/AuthMember.java`

```java
package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;

/**
 * 인증된 요청의 회원. 컨트롤러에서 {@code @AuthenticationPrincipal AuthMember}로 받는다.
 */
public record AuthMember(Long memberId, MemberRole role) {
}
```

`auth/jwt/JwtProvider.java`

```java
package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Access 토큰(JWT, HS256) 발급·검증. 토큰 원문은 로그에 남기지 않는다.
 */
@Component
public class JwtProvider {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey key;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtProvider(JwtProperties jwtProperties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.secret()));
        this.accessTokenTtl = jwtProperties.accessTokenTtl();
        this.clock = clock;
    }

    /** subject = 회원 ID, role 클레임 = 역할. */
    public String createAccessToken(Long memberId, MemberRole role) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    /** 서명·만료를 검증하고 회원 정보를 꺼낸다. 유효하지 않으면 빈 값. */
    public Optional<AuthMember> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(new AuthMember(
                    Long.valueOf(claims.getSubject()),
                    MemberRole.valueOf(claims.get(ROLE_CLAIM, String.class))));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
```

`auth/entity/RefreshTokenEntity.java`

```java
package com.delivery.auth.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * Refresh 토큰. 원문이 아니라 SHA-256 해시만 저장한다 (ADR 0006).
 */
@Entity
@Table(name = "refresh_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshTokenEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "is_revoked", nullable = false)
    private boolean revoked;

    private RefreshTokenEntity(Long memberId, String tokenHash, OffsetDateTime expiresAt) {
        this.memberId = memberId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    /** 새 Refresh 토큰을 발급 상태로 만든다. */
    public static RefreshTokenEntity issue(Long memberId, String tokenHash, OffsetDateTime expiresAt) {
        return new RefreshTokenEntity(memberId, tokenHash, expiresAt);
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
```

`auth/repository/RefreshTokenRepository.java`

```java
package com.delivery.auth.repository;

import com.delivery.auth.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Refresh 토큰 저장·폐기. 폐기는 조건부 UPDATE로 해서 WAS 여러 대의 동시 재발급 중 하나만 성공시킨다.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    /** 아직 폐기되지 않았을 때만 폐기한다. 반환값 0 = 이미 폐기된 토큰. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.revoked = true, r.updatedAt = :now "
            + "where r.id = :id and r.revoked = false")
    int revokeIfActive(@Param("id") Long id, @Param("now") OffsetDateTime now);

    /** 회원의 유효한 Refresh 토큰을 모두 폐기한다 (재사용 감지 시). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.revoked = true, r.updatedAt = :now "
            + "where r.memberId = :memberId and r.revoked = false")
    int revokeAllByMemberId(@Param("memberId") Long memberId, @Param("now") OffsetDateTime now);
}
```

`auth/vo/AuthLoginRequestVo.java`

```java
package com.delivery.auth.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 이메일 로그인 요청 (사장님·운영자).
 */
public record AuthLoginRequestVo(@NotBlank @Email String email, @NotBlank String password) {
}
```

`auth/vo/AuthTokens.java`

```java
package com.delivery.auth.vo;

import com.delivery.member.vo.MemberSummaryVo;

/**
 * 로그인·재발급 결과. 토큰은 쿠키로만 내려주고 응답 본문에 넣지 않는다.
 *
 * @param refreshToken 원문 (DB에는 해시만 저장)
 */
public record AuthTokens(String accessToken, String refreshToken, MemberSummaryVo member) {
}
```

`auth/vo/AuthMemberResponseVo.java`

```java
package com.delivery.auth.vo;

import com.delivery.member.entity.MemberRole;
import com.delivery.member.vo.MemberSummaryVo;

/**
 * 로그인한 회원 정보 응답 (로그인·재발급·내 정보).
 */
public record AuthMemberResponseVo(Long memberId, String nickname, MemberRole role) {

    public static AuthMemberResponseVo from(MemberSummaryVo member) {
        return new AuthMemberResponseVo(member.memberId(), member.nickname(), member.role());
    }
}
```

`auth/service/AuthService.java`

```java
package com.delivery.auth.service;

import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthTokens;

/**
 * 이메일 로그인, 토큰 재발급, 로그아웃.
 */
public interface AuthService {

    /** 이메일·비밀번호가 맞으면 토큰을 발급한다. 틀리면 LOGIN_FAILED (어느 쪽이 틀렸는지 알리지 않는다). */
    AuthTokens login(AuthLoginRequestVo request);

    /** Refresh 토큰을 교체하고 새 토큰을 발급한다. 재사용이 감지되면 그 회원의 토큰을 모두 폐기한다. */
    AuthTokens refresh(String refreshToken);

    /** Refresh 토큰을 폐기한다. 토큰이 없거나 모르는 토큰이면 아무것도 하지 않는다. */
    void logout(String refreshToken);
}
```

`auth/service/impl/AuthServiceImpl.java`

```java
package com.delivery.auth.service.impl;

import com.delivery.auth.entity.RefreshTokenEntity;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.repository.RefreshTokenRepository;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * 이메일 로그인·재발급·로그아웃 구현 (ADR 0006, 0016).
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final MemberService memberService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    /** 없는 이메일로 로그인할 때 비교에 쓰는 해시. 실제 계정 비교와 걸리는 시간을 맞추기 위한 값이다. */
    private final String dummyPasswordHash;

    public AuthServiceImpl(MemberService memberService, RefreshTokenRepository refreshTokenRepository,
                           JwtProvider jwtProvider, JwtProperties jwtProperties,
                           PasswordEncoder passwordEncoder, Clock clock) {
        this.memberService = memberService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtProvider = jwtProvider;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Override
    @Transactional
    public AuthTokens login(AuthLoginRequestVo request) {
        Optional<MemberCredentialVo> credential = memberService.findCredentialByEmail(request.email());
        // 없는 이메일도 BCrypt 비교를 한 번 해서, 응답 시간 차이로 가입 여부를 알 수 없게 한다
        String encodedPassword = credential.map(MemberCredentialVo::encodedPassword).orElse(dummyPasswordHash);
        boolean matches = passwordEncoder.matches(request.password(), encodedPassword);
        if (credential.isEmpty() || !matches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return issueTokens(credential.get().memberId());
    }

    // 재사용 감지 시 전체 폐기는 예외를 던져도 커밋돼야 한다
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthTokens refresh(String refreshToken) {
        RefreshTokenEntity saved = findByRawToken(refreshToken);
        OffsetDateTime now = OffsetDateTime.now(clock);

        // 이미 폐기된(교체된) 토큰이 다시 오면 탈취로 보고 그 회원의 토큰을 모두 폐기한다 (ADR 0006)
        if (refreshTokenRepository.revokeIfActive(saved.getId(), now) == 0) {
            refreshTokenRepository.revokeAllByMemberId(saved.getMemberId(), now);
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (saved.isExpired(now)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return issueTokens(saved.getMemberId());
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeIfActive(token.getId(), OffsetDateTime.now(clock)));
    }

    private RefreshTokenEntity findByRawToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
    }

    private AuthTokens issueTokens(Long memberId) {
        MemberSummaryVo member = memberService.getSummary(memberId);
        String refreshToken = generateRefreshToken();
        OffsetDateTime expiresAt = OffsetDateTime.now(clock).plus(jwtProperties.refreshTokenTtl());
        refreshTokenRepository.save(RefreshTokenEntity.issue(memberId, CryptoUtils.sha256Hex(refreshToken), expiresAt));
        return new AuthTokens(jwtProvider.createAccessToken(memberId, member.role()), refreshToken, member);
    }

    /** 32바이트 무작위 값(base64url). JWT가 아니라 DB 조회용 불투명 토큰이다. */
    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
```

- [ ] **Step 4: 통과 확인** — `./gradlew test --tests "com.delivery.auth.jwt.*"` → PASS (4개). `./gradlew build integrationTest` → 기존 테스트 모두 PASS (`RefreshTokenEntity` validate 포함).

- [ ] **Step 5: 커밋** — `git commit -m "feat(auth): JWT 발급·검증과 Refresh 토큰 로테이션 서비스"`

---

### Task 4: Security 설정·쿠키·API (통합 테스트)

**Files:**

- Create: `auth/cookie/AuthCookieProperties.java`, `auth/cookie/AuthCookieManager.java`, `auth/jwt/JwtAuthenticationFilter.java`, `auth/controller/AuthApiController.java`, `member/controller/MemberAdminApiController.java`
- Modify: `global/config/SecurityConfig.java` (전체 교체), `backend/src/test/java/com/delivery/health/controller/HealthApiControllerTest.java`
- Test: `backend/src/test/java/com/delivery/auth/AuthFlowIntegrationTest.java`

- [ ] **Step 1: 실패하는 통합 테스트 작성**

```java
package com.delivery.auth;

import com.delivery.member.service.MemberService;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.support.TestTags;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 로그인 → 내 정보 → 재발급(로테이션·재사용 감지) → 로그아웃, CSRF, 역할별 권한을 실제 DB로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
@Transactional
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberService memberService;

    private String ownerEmail;

    @BeforeEach
    void setUp() {
        ownerEmail = "owner-" + UUID.randomUUID() + "@test.com";
        memberService.registerOwner(new OwnerRegisterRequestVo(ownerEmail, PASSWORD, "테스트 사장님"));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
    }

    private Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as(name + " 쿠키").isNotNull();
        return cookie;
    }

    private MvcResult refresh(Cookie refreshCookie) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refreshCookie)).andReturn();
    }

    @Test
    void login_success_setsHttpOnlyCookies() throws Exception {
        MvcResult result = login(ownerEmail, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        Cookie access = cookie(result, "ACCESS_TOKEN");
        Cookie refresh = cookie(result, "REFRESH_TOKEN");
        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.getPath()).isEqualTo("/");
        assertThat(refresh.isHttpOnly()).isTrue();
        assertThat(refresh.getPath()).isEqualTo("/api/auth");
        assertThat(result.getResponse().getContentAsString()).contains("\"role\":\"OWNER\"");
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        MvcResult result = login(ownerEmail, "wrong-password");

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
    }

    @Test
    void login_withoutCsrf_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ownerEmail, PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_withAccessCookie_returnsMember_withoutToken_returns401() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("테스트 사장님"))
                .andExpect(jsonPath("$.data.role").value("OWNER"));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void me_withBearerHeader_returnsMember() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access.getValue()))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_rotates_andReusedOldTokenRevokesAll() throws Exception {
        Cookie first = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult rotated = refresh(first);
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        Cookie second = cookie(rotated, "REFRESH_TOKEN");
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        // 이미 교체된 토큰 재사용 → 거부 + 그 회원의 모든 토큰 폐기
        MvcResult reused = refresh(first);
        assertThat(reused.getResponse().getStatus()).isEqualTo(401);
        assertThat(reused.getResponse().getContentAsString()).contains("INVALID_REFRESH_TOKEN");
        assertThat(refresh(second).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void logout_revokesRefreshToken_andClearsCookies() throws Exception {
        Cookie refreshCookie = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult result = mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refreshCookie)).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "ACCESS_TOKEN").getMaxAge()).isZero();
        assertThat(cookie(result, "REFRESH_TOKEN").getMaxAge()).isZero();
        assertThat(refresh(refreshCookie).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void adminRegistersOwner_ownerForbidden_duplicateConflict() throws Exception {
        String adminEmail = "admin-" + UUID.randomUUID() + "@test.com";
        memberService.createAdminIfAbsent(adminEmail, PASSWORD);
        Cookie adminAccess = cookie(login(adminEmail, PASSWORD), "ACCESS_TOKEN");
        Cookie ownerAccess = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");
        String newOwner = "{\"email\":\"new-%s@test.com\",\"password\":\"password123\",\"nickname\":\"새 사장님\"}"
                .formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("새 사장님"));
        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_EMAIL"));
        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(ownerAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void csrfEndpoint_setsXsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf")).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "XSRF-TOKEN").isHttpOnly()).isFalse();
    }
}
```

- [ ] **Step 2: 실패 확인** — `./gradlew integrationTest --tests "com.delivery.auth.*"` → 컴파일 실패

- [ ] **Step 3: 구현**

`auth/cookie/AuthCookieProperties.java`

```java
package com.delivery.auth.cookie;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 토큰 쿠키 설정. 로컬(http)만 secure=false.
 */
@ConfigurationProperties(prefix = "auth.cookie")
public record AuthCookieProperties(boolean secure) {
}
```

`auth/cookie/AuthCookieManager.java`

```java
package com.delivery.auth.cookie;

import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.vo.AuthTokens;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Access·Refresh 토큰 쿠키를 내려주고 지운다. HttpOnly·SameSite=Lax (ADR 0006).
 */
@Component
@RequiredArgsConstructor
public class AuthCookieManager {

    public static final String ACCESS_TOKEN = "ACCESS_TOKEN";
    public static final String REFRESH_TOKEN = "REFRESH_TOKEN";
    /** Refresh 쿠키는 재발급·로그아웃 요청에만 실리게 경로를 제한한다 (ADR 0016). */
    public static final String REFRESH_TOKEN_PATH = "/api/auth";

    private final JwtProperties jwtProperties;
    private final AuthCookieProperties authCookieProperties;

    public void addTokens(HttpServletResponse response, AuthTokens tokens) {
        add(response, ACCESS_TOKEN, tokens.accessToken(), "/", jwtProperties.accessTokenTtl());
        add(response, REFRESH_TOKEN, tokens.refreshToken(), REFRESH_TOKEN_PATH, jwtProperties.refreshTokenTtl());
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS_TOKEN, "", "/", Duration.ZERO);
        add(response, REFRESH_TOKEN, "", REFRESH_TOKEN_PATH, Duration.ZERO);
    }

    private void add(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(authCookieProperties.secure())
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
```

`auth/jwt/JwtAuthenticationFilter.java`

```java
package com.delivery.auth.jwt;

import com.delivery.auth.cookie.AuthCookieManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * 요청의 Access 토큰을 검증해 인증 정보를 넣는다. 토큰이 없거나 틀리면 인증 없이 넘기고,
 * 보호된 경로면 Security가 401을 돌려준다. SecurityConfig에서만 등록한다(빈으로 만들면 서블릿 필터로 한 번 더 등록된다).
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        resolveToken(request).flatMap(jwtProvider::parse).ifPresent(member -> {
            UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                    member, null, List.of(new SimpleGrantedAuthority("ROLE_" + member.role().name())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        });
        chain.doFilter(request, response);
    }

    /** 쿠키를 먼저 보고, 없으면 Authorization 헤더를 본다 (ADR 0006: 나중에 모바일 앱은 헤더 사용). */
    private Optional<String> resolveToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (AuthCookieManager.ACCESS_TOKEN.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                    return Optional.of(cookie.getValue());
                }
            }
        }
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return Optional.of(header.substring(BEARER_PREFIX.length()));
        }
        return Optional.empty();
    }
}
```

`global/config/SecurityConfig.java` (전체 교체)

```java
package com.delivery.global.config;

import com.delivery.auth.jwt.JwtAuthenticationFilter;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * 인증·권한 설정. JWT는 쿠키(또는 Authorization 헤더)로 받고, 쿠키 인증이라 CSRF 토큰을 검사한다 (ADR 0006, 0016).
 * 401·403 응답도 GlobalExceptionHandler가 같은 ApiResponse 형태로 만든다.
 */
@Configuration
public class SecurityConfig {

    private final JwtProvider jwtProvider;
    private final HandlerExceptionResolver handlerExceptionResolver;

    public SecurityConfig(JwtProvider jwtProvider,
                          @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        this.jwtProvider = jwtProvider;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // XSRF-TOKEN 쿠키 → X-XSRF-TOKEN 헤더 (Spring Security 7 SPA 기본값)
                .csrf(csrf -> csrf.spa())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, e) -> handlerExceptionResolver.resolveException(
                                request, response, null, new BusinessException(ErrorCode.UNAUTHORIZED)))
                        .accessDeniedHandler((request, response, e) -> handlerExceptionResolver.resolveException(
                                request, response, null, new BusinessException(ErrorCode.FORBIDDEN))))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh", "/api/auth/logout")
                        .permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/owner/**").hasRole("OWNER")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** 사장님·운영자 비밀번호 단방향 암호화. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

`auth/controller/AuthApiController.java`

```java
package com.delivery.auth.controller;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.jwt.AuthMember;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthMemberResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.global.response.ApiResponse;
import com.delivery.member.service.MemberService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 이메일 로그인·토큰 재발급·로그아웃·내 정보 API. 토큰은 쿠키로만 내려준다.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthService authService;
    private final MemberService memberService;
    private final AuthCookieManager authCookieManager;

    /** CSRF 토큰 쿠키(XSRF-TOKEN)를 내려준다. 화면은 쓰기 요청 전에 쿠키가 없으면 호출한다. */
    @GetMapping("/csrf")
    public ApiResponse<Void> csrf(CsrfToken csrfToken) {
        // 지연 생성되는 토큰을 읽어야 응답에 쿠키가 실린다
        csrfToken.getToken();
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<AuthMemberResponseVo> login(@Valid @RequestBody AuthLoginRequestVo request,
                                                   HttpServletResponse response) {
        AuthTokens tokens = authService.login(request);
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthMemberResponseVo.from(tokens.member()));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthMemberResponseVo> refresh(
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthTokens tokens = authService.refresh(refreshToken);
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthMemberResponseVo.from(tokens.member()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(refreshToken);
        authCookieManager.clear(response);
        return ApiResponse.success(null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthMemberResponseVo> me(@AuthenticationPrincipal AuthMember authMember) {
        return ApiResponse.success(AuthMemberResponseVo.from(memberService.getSummary(authMember.memberId())));
    }
}
```

`member/controller/MemberAdminApiController.java`

```java
package com.delivery.member.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 운영자의 회원 관리 API. 사장님 계정은 회원가입이 아니라 운영자가 등록한다 (ADR 0016).
 */
@RestController
@RequestMapping("/api/admin/owners")
@RequiredArgsConstructor
public class MemberAdminApiController {

    private final MemberService memberService;

    @PostMapping
    public ApiResponse<OwnerRegisterResponseVo> registerOwner(@Valid @RequestBody OwnerRegisterRequestVo request) {
        return ApiResponse.success(memberService.registerOwner(request));
    }
}
```

`HealthApiControllerTest.java` — `SecurityConfig`가 `JwtProvider`를 받으므로 대역을 추가한다. 클래스 안에

```java
    // SecurityConfig가 JWT 필터를 만들 때 필요하다. 토큰이 없는 요청이라 동작은 쓰이지 않는다
    @MockitoBean
    private JwtProvider jwtProvider;
```

(import `com.delivery.auth.jwt.JwtProvider`, `org.springframework.test.context.bean.override.mockito.MockitoBean`)

- [ ] **Step 4: 통과 확인** — `./gradlew build integrationTest` → 전부 PASS.
    - `csrf()` 후처리기가 `csrf.spa()`와 맞지 않아 403이 나면 `csrf().asHeader()`로 바꿔 본다. 그래도 안 되면 오류를 보고한다.
    - `handlerExceptionResolver`로 401·403 본문이 비어 있으면(`jsonPath` 실패) 원인과 함께 보고한다.

- [ ] **Step 5: 커밋** — `git commit -m "feat(auth): 로그인·재발급·로그아웃 API, JWT 필터, CSRF, 사장님 등록 API"`

---

### Task 5: 프론트 — 공통 컴포넌트·API·로그인 화면·접근 제한

**Files:** (모두 `frontend/` 아래)

- Create: `types/auth.ts`, `lib/constants/authRoutes.ts`, `lib/api/auth.ts`, `components/common/Button.tsx`, `components/common/TextField.tsx`, `hooks/useAuth.ts`, `components/layout/RoleGuardLayout.tsx`, `components/layout/AccountBar.tsx`, `components/layout/EmailLoginForm.tsx`, `app/owner/login/page.tsx`, `app/admin/login/page.tsx`, `app/owner/(main)/layout.tsx`, `app/admin/(main)/layout.tsx`
- Move: `app/owner/page.tsx` → `app/owner/(main)/page.tsx`, `app/admin/page.tsx` → `app/admin/(main)/page.tsx` (`git mv`, 내용 그대로)
- Modify: `lib/api/client.ts` (전체 교체)
- Delete: `components/common/.gitkeep`, `components/layout/.gitkeep`, `hooks/.gitkeep`, `lib/constants/.gitkeep`

> 이 Next.js는 16 버전이다. 코드를 쓰기 전에 `frontend/node_modules/next/dist/docs/`에서 쓰는 기능(라우트 그룹, `useRouter`, 레이아웃)의 문서를 확인한다(`frontend/AGENTS.md`).

- [ ] **Step 1: 타입·상수·API 함수**

`types/auth.ts`

```ts
/**
 * 회원 역할. backend MemberRole과 짝을 이룬다.
 */
export type MemberRole = "CUSTOMER" | "OWNER" | "ADMIN";

/**
 * 로그인한 회원 정보. backend AuthMemberResponseVo와 짝을 이룬다.
 */
export interface AuthMember {
    memberId: number;
    nickname: string;
    role: MemberRole;
}

/**
 * 이메일 로그인 요청. backend AuthLoginRequestVo와 짝을 이룬다.
 */
export interface LoginRequest {
    email: string;
    password: string;
}
```

`lib/constants/authRoutes.ts`

```ts
/**
 * 역할별 로그인 화면 경로.
 */
export const LOGIN_PATH = {
    OWNER: "/owner/login",
    ADMIN: "/admin/login",
} as const;

/**
 * 현재 화면 경로에 맞는 로그인 화면 경로. 손님 로그인 화면은 간편 로그인 작업 때 추가한다.
 */
export function loginPathFor(pathname: string): string {
    if (pathname.startsWith("/admin")) {
        return LOGIN_PATH.ADMIN;
    }
    if (pathname.startsWith("/owner")) {
        return LOGIN_PATH.OWNER;
    }
    return "/";
}
```

`lib/api/client.ts` (전체 교체)

```ts
import type { ApiResponse } from "@/types/api";
import { loginPathFor } from "@/lib/constants/authRoutes";

/**
 * 백엔드가 내려준 에러를 감싸는 예외. code로 분기 처리할 수 있다.
 */
export class ApiError extends Error {
    code: string;

    constructor(code: string, message: string) {
        super(message);
        this.name = "ApiError";
        this.code = code;
    }
}

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";
const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);
/** 401이어도 재발급을 시도하지 않는 경로. 로그인·재발급 자체의 실패는 그대로 돌려준다. */
const NO_REFRESH_PATHS = [
    "/api/auth/login",
    "/api/auth/refresh",
    "/api/auth/logout",
];

/**
 * 진행 중인 재발급 요청. 여러 요청이 동시에 401을 받아도 재발급은 한 번만 보낸다.
 * 같은 Refresh 토큰을 두 번 보내면 서버가 재사용(탈취)으로 보고 모든 토큰을 폐기한다.
 */
let refreshPromise: Promise<boolean> | null = null;

function baseUrl(): string {
    return process.env.NEXT_PUBLIC_API_BASE_URL ?? "";
}

function readCookie(name: string): string | null {
    if (typeof document === "undefined") {
        return null;
    }
    const prefix = `${name}=`;
    const found = document.cookie
        .split("; ")
        .find((item) => item.startsWith(prefix));
    return found ? decodeURIComponent(found.slice(prefix.length)) : null;
}

/**
 * CSRF 토큰 쿠키가 없으면 서버에서 받아 온 뒤 값을 돌려준다.
 */
async function ensureCsrfToken(): Promise<string | null> {
    const existing = readCookie(CSRF_COOKIE);
    if (existing) {
        return existing;
    }
    await fetch(`${baseUrl()}/api/auth/csrf`, { credentials: "include" });
    return readCookie(CSRF_COOKIE);
}

async function send(path: string, init?: RequestInit): Promise<Response> {
    const method = (init?.method ?? "GET").toUpperCase();
    const headers = new Headers(init?.headers);
    headers.set("Content-Type", "application/json");
    if (!SAFE_METHODS.has(method)) {
        const csrfToken = await ensureCsrfToken();
        if (csrfToken) {
            headers.set(CSRF_HEADER, csrfToken);
        }
    }
    return fetch(`${baseUrl()}${path}`, {
        ...init,
        method,
        headers,
        credentials: "include",
    });
}

function refreshOnce(): Promise<boolean> {
    refreshPromise ??= send("/api/auth/refresh", { method: "POST" })
        .then((response) => response.ok)
        .catch(() => false)
        .finally(() => {
            refreshPromise = null;
        });
    return refreshPromise;
}

async function parse<T>(response: Response): Promise<T> {
    let body: ApiResponse<T>;
    try {
        body = (await response.json()) as ApiResponse<T>;
    } catch {
        throw new ApiError("NETWORK_ERROR", "서버와 연결하지 못했어요");
    }
    if (!body.success) {
        throw new ApiError(
            body.error?.code ?? "UNKNOWN",
            body.error?.message ?? "요청에 실패했어요",
        );
    }
    return body.data as T;
}

/** 재발급도 실패하면 현재 화면에 맞는 로그인 화면으로 보낸다. 이미 그 화면이면 이동하지 않는다. */
function redirectToLogin(): void {
    if (typeof window === "undefined") {
        return;
    }
    const target = loginPathFor(window.location.pathname);
    if (target !== window.location.pathname) {
        window.location.assign(target);
    }
}

/**
 * 백엔드 API를 호출하고 공통 응답(ApiResponse<T>)에서 data만 꺼내 반환한다.
 * 쿠키를 함께 보내고, 쓰기 요청에는 CSRF 헤더를 붙인다. 401이면 한 번 재발급한 뒤 원래 요청을 다시 보낸다 (ADR 0006).
 * 실패 응답이면 ApiError를 던진다.
 */
export async function apiFetch<T>(
    path: string,
    init?: RequestInit,
): Promise<T> {
    let response = await send(path, init);

    // CSRF 쿠키가 서버 토큰과 어긋났으면(예: 브라우저 재시작) 토큰을 새로 받아 한 번 다시 보낸다
    if (response.status === 403 && (await isCsrfInvalid(response))) {
        await fetch(`${baseUrl()}/api/auth/csrf`, { credentials: "include" });
        response = await send(path, init);
    }

    if (response.status === 401 && !NO_REFRESH_PATHS.includes(path)) {
        const refreshed = await refreshOnce();
        // 재발급이 실패해도 다른 탭이 먼저 재발급해 쿠키가 바뀌었을 수 있어 원래 요청을 한 번 더 보낸다 (쿠키는 탭끼리 공유)
        const retried = await send(path, init);
        if (refreshed || retried.status !== 401) {
            return parse<T>(retried);
        }
        redirectToLogin();
        return parse<T>(retried);
    }
    return parse<T>(response);
}

/**
 * 403 응답이 CSRF 토큰 불일치(CSRF_INVALID)인지 본문을 복제해 확인한다.
 */
async function isCsrfInvalid(response: Response): Promise<boolean> {
    try {
        const body = (await response.clone().json()) as ApiResponse<unknown>;
        return body.error?.code === "CSRF_INVALID";
    } catch {
        return false;
    }
}
```

`lib/api/auth.ts`

```ts
import { apiFetch } from "@/lib/api/client";
import type { AuthMember, LoginRequest } from "@/types/auth";

/**
 * 이메일 로그인. 성공하면 서버가 토큰 쿠키를 내려준다.
 */
export function login(request: LoginRequest): Promise<AuthMember> {
    return apiFetch<AuthMember>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 로그아웃. 서버가 Refresh 토큰을 폐기하고 토큰 쿠키를 지운다.
 */
export function logout(): Promise<void> {
    return apiFetch<void>("/api/auth/logout", { method: "POST" });
}

/**
 * 로그인한 회원 정보. 로그인하지 않았으면 ApiError(UNAUTHORIZED).
 */
export function fetchMe(): Promise<AuthMember> {
    return apiFetch<AuthMember>("/api/auth/me");
}
```

- [ ] **Step 2: 공통 컴포넌트** (디자인 시스템 Button·TextField 규격. 색·크기는 `globals.css` 토큰만 쓴다)

`components/common/Button.tsx`

```tsx
import type { ButtonHTMLAttributes } from "react";

export type ButtonVariant = "primary" | "secondary" | "danger" | "outline";
export type ButtonSize = "large" | "medium";

/** 변형별 색. primary는 한 화면에 하나만 쓴다. */
const VARIANT_CLASS: Record<ButtonVariant, string> = {
    primary: "bg-primary text-text-on-primary",
    secondary: "bg-bg-muted text-text-button-secondary",
    danger: "bg-danger text-text-on-primary",
    outline: "border border-border-default bg-white text-text-primary",
};

/** large 56px(화면 아래 주요 버튼), medium 48px(사장님 화면·카드 안). */
const SIZE_CLASS: Record<ButtonSize, string> = {
    large: "h-14 rounded-lg text-body",
    medium: "h-12 rounded-md text-body-sm",
};

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    variant?: ButtonVariant;
    size?: ButtonSize;
}

/**
 * 화면의 동작 하나를 실행하는 버튼. 처리 중에는 disabled로 잠그고 글자를 바꾼다(중복 요청 방지).
 */
export function Button({
    variant = "primary",
    size = "large",
    type = "button",
    className = "",
    ...props
}: ButtonProps) {
    return (
        <button
            type={type}
            className={`inline-flex items-center justify-center px-5 font-semibold disabled:opacity-50 ${VARIANT_CLASS[variant]} ${SIZE_CLASS[size]} ${className}`}
            {...props}
        />
    );
}
```

`components/common/TextField.tsx`

```tsx
import { useId, type InputHTMLAttributes } from "react";

interface TextFieldProps extends InputHTMLAttributes<HTMLInputElement> {
    label: string;
    /** 입력값 오류 문구. 있으면 테두리를 danger로 바꾸고 aria로 연결한다. */
    error?: string;
}

/**
 * 라벨이 위에 붙은 한 줄 입력창.
 */
export function TextField({
    label,
    error,
    id,
    className = "",
    ...props
}: TextFieldProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const errorId = `${inputId}-error`;

    return (
        <div className="flex flex-col gap-2">
            <label htmlFor={inputId} className="text-label text-text-secondary">
                {label}
            </label>
            <input
                id={inputId}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
                className={`h-12 rounded-md border bg-white px-4 text-body text-text-primary placeholder:text-text-placeholder ${error ? "border-danger" : "border-border-default"} ${className}`}
                {...props}
            />
            {error && (
                <p id={errorId} className="text-caption text-danger-text">
                    {error}
                </p>
            )}
        </div>
    );
}
```

- [ ] **Step 3: 로그인 상태 훅·역할 레이아웃**

`hooks/useAuth.ts`

```ts
"use client";

import { useEffect, useState } from "react";
import { fetchMe } from "@/lib/api/auth";
import type { AuthMember } from "@/types/auth";

/**
 * useAuth가 돌려주는 로그인 상태.
 */
export interface AuthState {
    member: AuthMember | null;
    loading: boolean;
}

/**
 * 로그인한 회원 정보를 불러온다. 로그인하지 않았으면 member가 null.
 */
export function useAuth(): AuthState {
    const [state, setState] = useState<AuthState>({
        member: null,
        loading: true,
    });

    useEffect(() => {
        let active = true;
        fetchMe()
            .then((member) => {
                if (active) {
                    setState({ member, loading: false });
                }
            })
            .catch(() => {
                if (active) {
                    setState({ member: null, loading: false });
                }
            });
        return () => {
            active = false;
        };
    }, []);

    return state;
}
```

`components/layout/AccountBar.tsx`

```tsx
"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Button } from "@/components/common/Button";
import { logout } from "@/lib/api/auth";

interface AccountBarProps {
    nickname: string;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
}

/**
 * 역할 화면 상단의 계정 표시와 로그아웃 버튼.
 */
export function AccountBar({ nickname, loginPath }: AccountBarProps) {
    const router = useRouter();
    const [pending, setPending] = useState(false);

    async function handleLogout() {
        setPending(true);
        try {
            await logout();
        } finally {
            router.replace(loginPath);
        }
    }

    return (
        <header className="flex items-center justify-between border-b border-border-default px-4 py-3">
            <span className="text-label text-text-secondary">{nickname}님</span>
            <Button
                variant="secondary"
                size="medium"
                onClick={handleLogout}
                disabled={pending}
            >
                {pending ? "로그아웃 중" : "로그아웃"}
            </Button>
        </header>
    );
}
```

`components/layout/RoleGuardLayout.tsx`

```tsx
"use client";

import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { AccountBar } from "@/components/layout/AccountBar";
import { useAuth } from "@/hooks/useAuth";
import type { MemberRole } from "@/types/auth";

interface RoleGuardLayoutProps {
    allowedRole: MemberRole;
    /** 로그인하지 않았거나 다른 역할일 때 보낼 로그인 화면 */
    loginPath: string;
    children: ReactNode;
}

/**
 * 역할 화면 공용 레이아웃. 허용된 역할만 내용을 보여 주고, 아니면 로그인 화면으로 보낸다.
 * 실제 권한 검사는 Spring이 API마다 한다. 이 제한은 사용 편의용이다.
 */
export function RoleGuardLayout({
    allowedRole,
    loginPath,
    children,
}: RoleGuardLayoutProps) {
    const { member, loading } = useAuth();
    const router = useRouter();
    const allowed = member?.role === allowedRole;

    useEffect(() => {
        if (!loading && !allowed) {
            router.replace(loginPath);
        }
    }, [loading, allowed, loginPath, router]);

    if (!member || !allowed) {
        return (
            <p className="p-6 text-body-sm text-text-secondary">
                로그인 상태를 확인하고 있어요
            </p>
        );
    }

    return (
        <div className="flex flex-1 flex-col">
            <AccountBar nickname={member.nickname} loginPath={loginPath} />
            {children}
        </div>
    );
}
```

`components/layout/EmailLoginForm.tsx`

```tsx
"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { Button } from "@/components/common/Button";
import { TextField } from "@/components/common/TextField";
import { login, logout } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import type { MemberRole } from "@/types/auth";

interface EmailLoginFormProps {
    title: string;
    expectedRole: MemberRole;
    /** 로그인 성공 후 이동할 화면 */
    successPath: string;
    /** 다른 역할 계정으로 로그인했을 때 보여 줄 문구 */
    wrongRoleMessage: string;
}

/**
 * 사장님·운영자 이메일 로그인 폼. 다른 역할 계정으로 로그인하면 바로 로그아웃하고 안내한다.
 */
export function EmailLoginForm({
    title,
    expectedRole,
    successPath,
    wrongRoleMessage,
}: EmailLoginFormProps) {
    const router = useRouter();
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            const member = await login({ email, password });
            if (member.role !== expectedRole) {
                await logout();
                setError(wrongRoleMessage);
                return;
            }
            router.replace(successPath);
        } catch (e) {
            setError(
                e instanceof ApiError
                    ? e.message
                    : "로그인하지 못했어요. 잠시 후 다시 시도해 주세요",
            );
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <main className="flex flex-1 items-center justify-center px-4 py-10">
            <form
                onSubmit={handleSubmit}
                noValidate
                className="flex w-full max-w-sm flex-col gap-6"
            >
                <h1 className="text-title-2 text-text-primary">{title}</h1>
                <div className="flex flex-col gap-4">
                    <TextField
                        label="이메일"
                        type="email"
                        autoComplete="username"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        required
                    />
                    <TextField
                        label="비밀번호"
                        type="password"
                        autoComplete="current-password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        required
                    />
                </div>
                {error && (
                    <p role="alert" className="text-label text-danger-text">
                        {error}
                    </p>
                )}
                <Button
                    type="submit"
                    disabled={submitting || !email || !password}
                >
                    {submitting ? "로그인 중" : "로그인"}
                </Button>
            </form>
        </main>
    );
}
```

- [ ] **Step 4: 화면 배치**

```bash
cd C:/ClaudeCode/delivery-ws/delivery/frontend
mkdir -p "app/owner/(main)" "app/admin/(main)" app/owner/login app/admin/login
git mv app/owner/page.tsx "app/owner/(main)/page.tsx"
git mv app/admin/page.tsx "app/admin/(main)/page.tsx"
git rm -q components/common/.gitkeep components/layout/.gitkeep hooks/.gitkeep lib/constants/.gitkeep
```

`app/owner/(main)/layout.tsx`

```tsx
import type { ReactNode } from "react";
import { RoleGuardLayout } from "@/components/layout/RoleGuardLayout";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

/**
 * 사장님 화면 공통 레이아웃. 로그인한 사장님만 볼 수 있다. 로그인 화면(/owner/login)은 이 그룹 밖에 있다.
 */
export default function OwnerMainLayout({ children }: { children: ReactNode }) {
    return (
        <RoleGuardLayout allowedRole="OWNER" loginPath={LOGIN_PATH.OWNER}>
            {children}
        </RoleGuardLayout>
    );
}
```

`app/admin/(main)/layout.tsx`

```tsx
import type { ReactNode } from "react";
import { RoleGuardLayout } from "@/components/layout/RoleGuardLayout";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

/**
 * 운영자 화면 공통 레이아웃. 로그인한 운영자만 볼 수 있다. 로그인 화면(/admin/login)은 이 그룹 밖에 있다.
 */
export default function AdminMainLayout({ children }: { children: ReactNode }) {
    return (
        <RoleGuardLayout allowedRole="ADMIN" loginPath={LOGIN_PATH.ADMIN}>
            {children}
        </RoleGuardLayout>
    );
}
```

`app/owner/login/page.tsx`

```tsx
import { EmailLoginForm } from "@/components/layout/EmailLoginForm";

/**
 * 사장님 로그인 화면 (O1). "/owner/login" 경로.
 */
export default function OwnerLoginPage() {
    return (
        <EmailLoginForm
            title="사장님 로그인"
            expectedRole="OWNER"
            successPath="/owner"
            wrongRoleMessage="사장님 계정으로 로그인해 주세요"
        />
    );
}
```

`app/admin/login/page.tsx`

```tsx
import { EmailLoginForm } from "@/components/layout/EmailLoginForm";

/**
 * 운영자 로그인 화면. "/admin/login" 경로.
 */
export default function AdminLoginPage() {
    return (
        <EmailLoginForm
            title="운영자 로그인"
            expectedRole="ADMIN"
            successPath="/admin"
            wrongRoleMessage="운영자 계정으로 로그인해 주세요"
        />
    );
}
```

- [ ] **Step 5: 확인** — `cd frontend && npm run build && npm run lint` → 둘 다 통과. 빌드 결과의 라우트 목록에 `/owner`, `/owner/login`, `/admin`, `/admin/login`이 있어야 한다. 실패하면 Next 16 문서를 확인해 고치고, 계획과 달라진 점을 보고한다.

- [ ] **Step 6: 커밋** — `git add -A frontend && git commit -m "feat(front): 사장님·운영자 로그인 화면과 역할별 접근 제한, CSRF·토큰 재발급 처리"`

---

> **Task 5 코드 리뷰 반영 (구현 후, 커밋 `895d6f4`)** — 최종 코드는 저장소가 기준이다. 위 코드 블록과 다른 점:
>
> - `cacheComponents`는 떠난 화면을 `<Activity mode="hidden">`으로 숨겨 상태를 유지한다. 그래서 로그인 성공·로그아웃·역할 불일치 이동은 `router.replace` 대신 `window.location.replace`(새로 불러오기)를 쓴다. 로그인 폼의 비밀번호와 이전 계정 상태가 남지 않게 하기 위해서다.
> - `apiFetch(path, init, { redirectOnUnauthorized })`: `fetchMe`는 `false`로 호출해 로그인 확인만으로는 이동하지 않는다. 이동은 `RoleGuardLayout`이 맡는다.
> - `Content-Type: application/json`은 본문이 있고, FormData가 아니고, 호출하는 쪽이 지정하지 않았을 때만 붙인다.
> - 네트워크 오류는 `ApiError("NETWORK_ERROR")`로 통일한다. CSRF 토큰 요청도 재발급처럼 한 번만 보낸다(`requestCsrfToken`). `client.ts`는 브라우저 전용이다.
> - 접근성: 로그인 오류 문구를 `aria-describedby`로 입력창에 연결하고, 확인 중 문구에 `role="status"`를 붙인다. Button·TextField에 포커스 표시를 추가한다.

---

### Task 6: 문서

**Files:**

- Create: `docs/adr/0016-email-login-jwt-csrf.md`, `docs/api/auth.md`
- Modify: `docs/adr/0006-login-jwt-social.md`(상태 줄만), `.claude/rules/backend.md`, `.claude/rules/frontend.md`, `.notes/2026-12-15-handoff.md`

- [ ] **Step 1: ADR 0016** — 형식은 기존 ADR(예: `docs/adr/0015-env-secrets-only.md`)을 따른다. 내용:
    - 배경: 이메일 로그인 구현을 앞두고 JWT 구현 방식, 쿠키 인증의 CSRF 방어, 사장님 계정 생성 방법, Refresh 쿠키 경로를 정해야 했다.
    - 선택지·결정 표: ① JWT — jjwt + 직접 필터(채택, 국내 현업 방식) vs Spring Resource Server ② CSRF — SameSite=Lax + `csrf.spa()` 토큰(채택, 이중 방어) vs SameSite만 ③ 사장님 계정 — 운영자 등록 API(채택, 실제 서비스 흐름에 가까움. 화면은 5단계) vs 로컬 샘플 데이터 vs 회원가입 ④ Refresh 쿠키 `Path=/api/auth`(채택: 로그아웃도 Refresh 토큰을 받아 폐기) vs `/api/auth/refresh`
    - 결과: 운영자 계정은 `ADMIN_EMAIL`·`ADMIN_PASSWORD`로 앱 시작 시 생성. 새 환경 변수 `JWT_SECRET`·`CRYPTO_ENCRYPT_KEY`·`CRYPTO_HMAC_KEY`. ADR 0006의 Refresh 쿠키 경로 항목을 대체. 규칙 위치: `.claude/rules/backend.md` — 인증, `.claude/rules/frontend.md` — 인증
    - 결과에 추가(코드 리뷰 반영): ⑤ Refresh 재사용 감지에 **10초 유예** — 방금 교체된 토큰이 10초 안에 다시 오면 여러 탭의 동시 재발급으로 보고 401만 돌려주고, 그보다 늦은 재사용만 탈취로 보고 전체 폐기한다. 프론트는 재발급이 실패해도 원래 요청을 한 번 더 보낸다(다른 탭이 갱신한 쿠키 사용). ⑥ CSRF 불일치는 `CSRF_INVALID`(403)로 권한 부족(`FORBIDDEN`)과 구분하고, 프론트는 토큰을 새로 받아 한 번 재시도한다. ⑦ Bearer 헤더로 인증하는 요청에도 CSRF가 걸린다 — 모바일 앱을 만들 때 다시 검토한다. ⑧ JWT의 역할은 바뀌어도 Access 토큰 만료(최대 30분)까지 예전 값이 남는다. ⑨ 만료·폐기된 `refresh_token` 행 정리와 로그인 시도 제한은 후속 작업
- [ ] **Step 2: ADR 0006** — 상태 줄을 `확정 (Refresh 쿠키 경로는 일부 대체됨 → 0016)`으로. 본문은 고치지 않는다.
- [ ] **Step 3: `backend.md` 인증 절** — 아래로 교체·추가
    - "JWT 필터는 쿠키와 `Authorization: Bearer` 헤더를 모두 확인한다." → "JWT는 jjwt로 발급·검증하고, `auth/jwt/JwtAuthenticationFilter`(`OncePerRequestFilter`)가 쿠키 → `Authorization: Bearer` 헤더 순으로 읽는다. 필터는 빈으로 만들지 않고 `SecurityConfig`에서만 등록한다."
    - Refresh 쿠키 `Path` 문장의 `/api/auth/refresh` → `/api/auth` (ADR 0016)
    - 추가: "쿠키 인증이라 CSRF를 켠다(`csrf.spa()`: `XSRF-TOKEN` 쿠키 → `X-XSRF-TOKEN` 헤더). GET 요청은 데이터를 바꾸지 않는다."
    - 추가: "Refresh 토큰 재발급은 `UPDATE ... WHERE id = ? AND is_revoked = false`의 변경 행 수로 판정한다(0이면 재사용 → 전체 폐기)."
    - 추가: "401·403 응답은 `SecurityConfig`가 `HandlerExceptionResolver`로 넘겨 `GlobalExceptionHandler`가 만든다."
    - 암호화 절의 예시 `CryptoUtils.hmac(EmailUtils.normalize(inputEmail))` → `CryptoUtils.hmac(EmailUtils.normalize(inputEmail), cryptoProperties.hmacKeyBytes())`, 그리고 "키는 `global/crypto/CryptoProperties`가 읽어 넘긴다(유틸은 키를 보관하지 않는다)" 한 줄 추가
- [ ] **Step 4: `frontend.md` 인증 절** — 추가
    - "`apiFetch`는 쓰기 요청에 `X-XSRF-TOKEN` 헤더를 붙인다. `XSRF-TOKEN` 쿠키가 없으면 `GET /api/auth/csrf`로 먼저 받는다."
    - "401 재발급은 동시에 여러 요청이 실패해도 한 번만 보낸다(같은 Refresh 토큰을 두 번 쓰면 서버가 전부 폐기한다)."
    - "역할 화면은 `app/{owner|admin}/(main)/layout.tsx`에서 `RoleGuardLayout`으로 감싼다. 로그인 화면은 `(main)` 밖에 둔다."
- [ ] **Step 5: `docs/api/auth.md`** — §2의 API 표와 오류 코드, 그리고 아래 사장님 등록 예시(Git Bash)

```bash
# 백엔드(8080)가 떠 있을 때. 운영자 계정으로 로그인한 뒤 사장님을 등록한다
JAR=$(mktemp)
API=http://localhost:8080
xsrf() { awk '$6=="XSRF-TOKEN"{print $7}' "$JAR"; }

curl -s -c "$JAR" -b "$JAR" "$API/api/auth/csrf" > /dev/null
read -p "운영자 이메일: " ADMIN_EMAIL; read -s -p "운영자 비밀번호: " ADMIN_PASSWORD; echo
curl -s -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" -H "Content-Type: application/json" \
    -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" "$API/api/auth/login"; echo

curl -s -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" -H "Content-Type: application/json" \
    -d '{"email":"owner1@test.com","password":"owner-pass-1","nickname":"테스트 사장님"}' \
    "$API/api/admin/owners"; echo
rm -f "$JAR"
```

- [ ] **Step 6: 인수인계** — `.notes/2026-12-15-handoff.md` 7번 ①②③을 완료로 표시하고, "새 환경 변수 5개(§1)와 `.env.example` 갱신은 사용자 몫"을 적는다.
- [ ] **Step 7: 커밋** — `git commit -m "docs(auth): ADR 0016, 인증 규칙·API 명세 갱신"`

---

### Task 7: 실제 실행 확인 (컨트롤러가 직접)

- [ ] 백엔드 `./gradlew bootRun`, 프론트 `npm run dev` 실행. 서버 로그에 운영자 계정 경고가 없는지 확인(§1 설정 시).
- [ ] `docs/api/auth.md`의 curl로 사장님 계정 등록 → `{"success":true,...}`
- [ ] 브라우저(Playwright)로:
    1. `http://localhost:3000/owner` → `/owner/login`으로 이동
    2. 틀린 비밀번호 → "이메일 또는 비밀번호를 확인해 주세요"
    3. 사장님 계정 로그인 → `/owner`, 상단에 "테스트 사장님님"과 로그아웃
    4. 개발자 도구 쿠키: `ACCESS_TOKEN`(HttpOnly, Path=/), `REFRESH_TOKEN`(HttpOnly, Path=/api/auth), `XSRF-TOKEN`
    5. 로그아웃 → `/owner/login`, 다시 `/owner` 접근 시 로그인 화면
    6. `/admin/login`에서 사장님 계정 로그인 → "운영자 계정으로 로그인해 주세요"
    7. 운영자 계정으로 `/admin/login` → `/admin`
- [ ] 띄운 서버 종료 → push → PR (본문에 확인 방법) → 사용자 확인 후 머지

---

## 부록 A. 내일 개발자 콘솔 등록용 (간편 로그인)

Spring Security OAuth2 Client의 기본 콜백 경로는 `/login/oauth2/code/{registrationId}`다.

| 제공자 | 로컬 Redirect URI                                | 운영 Redirect URI (도메인 정해지면)         | 받아 올 값                 |
| ------ | ------------------------------------------------ | ------------------------------------------- | -------------------------- |
| 카카오 | `http://localhost:3000/login/oauth2/code/kakao`  | `https://{도메인}/login/oauth2/code/kakao`  | REST API 키, Client Secret |
| 네이버 | `http://localhost:3000/login/oauth2/code/naver`  | `https://{도메인}/login/oauth2/code/naver`  | Client ID, Client Secret   |
| 구글   | `http://localhost:3000/login/oauth2/code/google` | `https://{도메인}/login/oauth2/code/google` | Client ID, Client Secret   |

- 로컬은 브라우저가 Next.js(3000)를 보므로 3000으로 등록한다. 간편 로그인 작업 때 `next.config.ts` rewrite에 `/oauth2/**`·`/login/oauth2/**`를 추가하고, Spring의 `redirect-uri`를 프로파일별 yml에 명시한다.
- 카카오: 동의 항목에서 **닉네임** 필수, 이메일은 선택(이메일을 식별자로 쓰지 않는다 — ADR 0006). 보안 탭에서 Client Secret 사용 설정.
- 네이버: 서비스 URL `http://localhost:3000`, 제공 정보는 별명(닉네임).
- 구글: OAuth 동의 화면(외부, 테스트 사용자에 본인 추가) → 사용자 인증 정보에서 "웹 애플리케이션" 클라이언트 생성.
- 받은 Client Secret은 `backend/.env`에만 둔다(ADR 0015). 채팅에 붙여 넣지 않는다.

## 부록 B. 자체 점검

| 요구                                                         | 반영                                                             |
| ------------------------------------------------------------ | ---------------------------------------------------------------- |
| Access 30분·Refresh 14일, HttpOnly·Secure·SameSite=Lax       | `application.yml` `jwt`, `AuthCookieManager`                     |
| Refresh 해시 저장·로테이션·재사용 시 전체 폐기               | `AuthServiceImpl.refresh`, `RefreshTokenRepository`, 통합 테스트 |
| 쿠키 + Bearer 헤더 둘 다                                     | `JwtAuthenticationFilter`, `me_withBearerHeader_returnsMember`   |
| 이메일 AES-256-GCM 암호화 + HMAC 해시, 정규화                | `EncryptConverter`, `MemberServiceImpl.hashEmail`, 통합 테스트   |
| BCrypt                                                       | `SecurityConfig.passwordEncoder`                                 |
| 운영자 계정 초기 생성 (회원가입 아님)                        | `AdminAccountInitializer`                                        |
| `/api/admin/**` ADMIN, `/api/owner/**` OWNER                 | `SecurityConfig`, `adminRegistersOwner_ownerForbidden...`        |
| 컨트롤러 try-catch 금지, 예외는 GlobalExceptionHandler 한 곳 | 401·403도 `HandlerExceptionResolver` 경유                        |
| 다른 도메인은 Service 인터페이스로                           | auth → `MemberService`                                           |
| 키는 환경 변수만, 토큰·이메일 로그 금지                      | §1, 로그 문구                                                    |
| 프론트: 토큰 JS 저장 금지, `lib/api`만 fetch, 401 재발급 1회 | `client.ts`                                                      |
| 접근 제한은 공용 레이아웃 한 곳                              | `RoleGuardLayout`                                                |
| 디자인 토큰만, 간격 1~10 단계                                | `Button`·`TextField`·폼 클래스                                   |
