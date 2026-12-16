# 손님 간편 로그인(카카오·네이버·구글) 계획

**확인한 시안 파일:** `Login.dc.html` (모바일 390×844). PC 시안은 없어 같은 내용을 가운데 카드로 둔다(사장님 로그인 카드와 같은 폭 규칙).

**기준 ADR:** 0006(로그인·JWT·간편 로그인), 0007(다중 WAS — 세션 금지), 0010(암호화), 0015(비밀값만 env), 0016(JWT 쿠키·CSRF). 이번에 **ADR 0018**을 새로 쓴다.

## 0. 결정 (사용자 승인 2026-12-16)

| #   | 결정             | 내용                                                                                                                                                                                         |
| --- | ---------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| S1  | 인가 요청 보관   | `HttpSession` 대신 **AES-GCM 암호화 쿠키** `OAUTH2_AUTH_REQUEST` (5분, HttpOnly, SameSite=Lax, Path=/). `CryptoUtils`·`CryptoProperties` 재사용                                              |
| S2  | 첫 로그인        | 손님(`CUSTOMER`) **자동 가입**. 닉네임만 저장, 이메일은 요청·저장하지 않음                                                                                                                   |
| S3  | 손님 로그인 화면 | `/login`                                                                                                                                                                                     |
| S4  | 로컬 콜백        | `application-local.yml`에 제공자별 `redirect-uri: http://localhost:3000/login/oauth2/code/{registrationId}` 명시. Next 개발 서버가 `/oauth2/**`·`/login/oauth2/**`를 Spring(8080)으로 넘긴다 |
| S5  | 진행 순서        | PR ① 공통 기반 + 카카오 + `/login` 화면 → PR ② 네이버 → PR ③ 구글                                                                                                                            |
| S6  | 실패             | `/login?error=social`로 돌려보내고 "로그인하지 못했어요. 다시 시도해 주세요" 표시                                                                                                            |
| S7  | scope            | 카카오 `profile_nickname`, 네이버 별명(콘솔 설정, scope 없음), 구글 `profile` (openid 없이 → OIDC 아님)                                                                                      |

## 1. 함정 (구현 전에 반드시 읽을 것)

1. **인가된 클라이언트 메모리 누적** — Boot가 기본으로 `InMemoryOAuth2AuthorizedClientService`를 만들어 로그인할 때마다 제공자 토큰을 서버 메모리에 쌓는다(계속 늘고, WAS마다 다름). 우리는 로그인 후 제공자 API를 다시 부르지 않으므로 **아무것도 저장하지 않는 `OAuth2AuthorizedClientRepository`**를 `oauth2Login().authorizedClientRepository(...)`에 넣는다.
2. **기본 로그인 페이지** — `oauth2Login`을 켜면 Spring이 백엔드 `/login`에 기본 페이지를 만든다. `.loginPage("/login")`을 지정해 끈다. 401은 기존 `authenticationEntryPoint`(JSON)가 그대로 처리한다.
3. **리다이렉트 주소** — Next 프록시를 거치면 Tomcat `sendRedirect("/")`가 `http://localhost:8080/`처럼 절대 주소로 바뀔 수 있다. `server.tomcat.use-relative-redirects: true`로 상대 주소(`/`)를 유지한다.
4. **세션 생성 금지** — 응답에 `JSESSIONID`가 생기면 안 된다. 인가 요청 저장소·인가된 클라이언트 저장소를 모두 바꾼 뒤 테스트로 확인한다.
5. **쿠키 크기** — 직렬화한 `OAuth2AuthorizationRequest`를 암호화하면 약 2~3KB. 4KB를 넘으면 브라우저가 버리므로 테스트에서 길이를 확인한다.
6. **닉네임 없음** — 사용자가 동의하지 않거나 값이 비면 `member.nickname`(NOT NULL, 50자)에 넣을 수 없다. 비어 있으면 `"손님"`, 50자를 넘으면 자른다.
7. **동시 첫 로그인** — 같은 계정으로 두 탭이 동시에 첫 로그인하면 `social_account` 유니크 제약 위반. 잡아서 다시 조회한다.

## 2. 제공자 정보

| 제공자 | registrationId | 인가 / 토큰 / 사용자 정보                                                                                                   | 고유 ID       | 닉네임                           | 인증 방식            |
| ------ | -------------- | --------------------------------------------------------------------------------------------------------------------------- | ------------- | -------------------------------- | -------------------- |
| 카카오 | `kakao`        | `https://kauth.kakao.com/oauth/authorize` / `https://kauth.kakao.com/oauth/token` / `https://kapi.kakao.com/v2/user/me`     | `id` (숫자)   | `kakao_account.profile.nickname` | `client_secret_post` |
| 네이버 | `naver`        | `https://nid.naver.com/oauth2.0/authorize` / `https://nid.naver.com/oauth2.0/token` / `https://openapi.naver.com/v1/nid/me` | `response.id` | `response.nickname`              | `client_secret_post` |
| 구글   | `google`       | Spring 내장 (`CommonOAuth2Provider.GOOGLE`)                                                                                 | `sub`         | `name`                           | 내장 기본값          |

- Client ID는 비밀값이 아니라 `application.yml`에 직접 쓴다(ADR 0015). 시크릿만 env: `KAKAO_CLIENT_SECRET`, `NAVER_CLIENT_SECRET`, `GOOGLE_CLIENT_SECRET` (사용자가 `backend/.env`·`.env.example`에 이미 추가).
- Client ID: 카카오 `af69c9a15240b9a63fa2c46856b2d0d5`, 네이버 `_6ojV0TVWsuBKkIhQxBF`, 구글 `1059668781244-cmaej2t99p0jqfk3a6k04j0d5hln1anq.apps.googleusercontent.com`
- 네이버 문서는 이번에 직접 열지 못했다(사이트 차단). PR ②에서 실제 응답으로 필드 이름을 확인한다.

## 3. 파일

### 백엔드 (`backend/src/main/java/com/delivery/`)

| 파일                                                         | 할 일                                                                                                                                                                                                      |
| ------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `member/entity/SocialProvider.java`                          | 새로 — enum `KAKAO`, `NAVER`, `GOOGLE`. `social_account.provider` 값의 단일 출처                                                                                                                           |
| `member/entity/SocialAccountEntity.java`                     | 새로 — `social_account` 매핑. `static link(memberId, provider, providerUserId)`                                                                                                                            |
| `member/repository/SocialAccountRepository.java`             | 새로 — `Optional<SocialAccountEntity> findByProviderAndProviderUserId(...)`                                                                                                                                |
| `member/entity/MemberEntity.java`                            | `static createSocialMember(String nickname)` 추가 (role `CUSTOMER`, email·password null)                                                                                                                   |
| `member/service/MemberService.java` + `impl`                 | `Optional<Long> findMemberIdBySocial(SocialProvider, String)`, `Long registerSocialCustomer(SocialProvider, String, String nickname)` 추가 (닉네임 기본값·자르기는 여기서)                                 |
| `auth/oauth/OAuthUserInfo.java`                              | 새로 — record `(SocialProvider provider, String providerUserId, String nickname)` + `static from(String registrationId, Map<String, Object> attributes)` (제공자별 switch)                                 |
| `auth/oauth/CookieOAuth2AuthorizationRequestRepository.java` | 새로 — 인가 요청 암호화 쿠키 저장소 (§4)                                                                                                                                                                   |
| `auth/oauth/NoOpOAuth2AuthorizedClientRepository.java`       | 새로 — 저장하지 않는 저장소 (함정 1)                                                                                                                                                                       |
| `auth/oauth/OAuth2LoginSuccessHandler.java`                  | 새로 — 회원 조회/가입 → JWT 쿠키 → `/` 리다이렉트                                                                                                                                                          |
| `auth/oauth/OAuth2LoginFailureHandler.java`                  | 새로 — `/login?error=social` 리다이렉트. 원인은 `log.warn`(토큰·코드 값은 남기지 않음)                                                                                                                     |
| `auth/service/AuthService.java` + `impl`                     | `AuthTokens loginSocial(OAuthUserInfo)` 추가 — 조회 → 없으면 가입(유니크 위반 시 재조회) → `issueTokens`                                                                                                   |
| `auth/cookie/AuthCookieManager.java`                         | 쿠키 만드는 `add(...)`를 인가 요청 쿠키도 쓰도록 `addCookie(response, name, value, path, maxAge)`로 공개하거나, 같은 속성(HttpOnly·Secure·Lax) 빌더를 재사용한다. 쿠키 속성 코드를 두 곳에 복사하지 않는다 |
| `global/config/SecurityConfig.java`                          | `.oauth2Login(...)` 추가 (§5)                                                                                                                                                                              |
| `resources/application.yml`                                  | 카카오 registration·provider, `server.tomcat.use-relative-redirects: true`                                                                                                                                 |
| `resources/application-local.yml`                            | 카카오 `redirect-uri` 로컬 주소                                                                                                                                                                            |

### 프론트엔드 (`frontend/`)

| 파일                                       | 할 일                                                                                                          |
| ------------------------------------------ | -------------------------------------------------------------------------------------------------------------- |
| `app/(customer)/login/page.tsx`            | 새로 — 시안 `Login.dc.html` 그대로. `export const instant = false` 불필요(로그인 확인 없음)                    |
| `components/layout/SocialLoginButtons.tsx` | 새로 — 제공자 버튼 목록. `<a href="/oauth2/authorization/{id}">` (전체 페이지 이동)                            |
| `lib/constants/socialLogin.ts`             | 새로 — `SOCIAL_PROVIDERS` 배열(`id`, `label`, 색 클래스). PR ①은 카카오만, PR ②·③에서 한 줄씩 추가             |
| `app/globals.css`                          | 토큰 추가: `--color-kakao: #fee500`, `--color-kakao-text: #191919`, `--color-naver: #03c75a` (제3자 브랜드 색) |
| `lib/constants/authRoutes.ts`              | `LOGIN_PATH.CUSTOMER = "/login"`, `loginPathFor`의 손님 기본값을 `/login`으로                                  |
| `next.config.ts`                           | 개발 rewrite에 `/oauth2/:path*`, `/login/oauth2/:path*` → `http://localhost:8080/...` 추가                     |

### 문서

| 파일                               | 할 일                                                             |
| ---------------------------------- | ----------------------------------------------------------------- |
| `docs/adr/0018-social-login.md`    | 새로 — S1·S2·S7·함정 1~3의 배경·선택지·결정·이유                  |
| `docs/api/auth.md`                 | "간편 로그인" 절 추가: 흐름, 경로, 실패 리다이렉트                |
| `docs/design/screens.md`           | `/login` 손님 로그인 ↔ `Login.dc.html`                            |
| `.claude/rules/backend.md` 인증 절 | 인가 요청 쿠키 저장소·저장 안 하는 인가 클라이언트 저장소 한 줄씩 |

## 4. 인가 요청 쿠키 저장소

```java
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
        // 쿠키 없음·복호화 실패(변조·다른 키)·역직렬화 실패는 모두 null → Spring이 인가 실패로 처리
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                         HttpServletRequest request, HttpServletResponse response) {
        // null이면 쿠키 삭제. 아니면 SerializationUtils로 직렬화 → base64 → CryptoUtils.encrypt → 쿠키(5분)
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
                                                                 HttpServletResponse response) {
        // load 후 쿠키 삭제(Max-Age=0)하고 load 결과를 돌려준다
    }
}
```

- 역직렬화는 **AES-GCM 복호화(위변조 검증)를 통과한 값만** 한다. 복호화 전 값을 역직렬화하지 않는다.
- 직렬화는 `org.springframework.util.SerializationUtils` 대신 직접 `ObjectInputStream`을 쓰면 `OAuth2AuthorizationRequest`만 허용하도록 `ObjectInputFilter`를 건다 — 둘 중 짧은 쪽으로 하되, 복호화 이후에만 실행됨을 주석으로 남긴다.

## 5. SecurityConfig 추가분

```java
.oauth2Login(oauth2 -> oauth2
        .loginPage("/login")  // 백엔드 기본 로그인 페이지 생성을 끈다 (화면은 Next.js /login)
        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestRepository(authorizationRequestRepository))
        .authorizedClientRepository(new NoOpOAuth2AuthorizedClientRepository())
        .successHandler(oAuth2LoginSuccessHandler)
        .failureHandler(oAuth2LoginFailureHandler))
```

- `/oauth2/authorization/**`, `/login/oauth2/code/**`는 OAuth2 필터가 인가 검사 전에 처리하므로 `authorizeHttpRequests`에 따로 열 필요가 없다. 테스트로 확인하고, 안 되면 `permitAll` 추가.

## 6. application.yml (카카오, PR ①)

```yaml
spring:
    security:
        oauth2:
            client:
                registration:
                    kakao:
                        client-id: af69c9a15240b9a63fa2c46856b2d0d5
                        client-secret: ${KAKAO_CLIENT_SECRET}
                        client-authentication-method: client_secret_post
                        authorization-grant-type: authorization_code
                        scope: profile_nickname
                        client-name: Kakao
                provider:
                    kakao:
                        authorization-uri: https://kauth.kakao.com/oauth/authorize
                        token-uri: https://kauth.kakao.com/oauth/token
                        user-info-uri: https://kapi.kakao.com/v2/user/me
                        user-name-attribute: id

server:
    tomcat:
        use-relative-redirects: true
```

`application-local.yml`:

```yaml
spring:
    security:
        oauth2:
            client:
                registration:
                    kakao:
                        redirect-uri: http://localhost:3000/login/oauth2/code/kakao
```

## 7. 작업 순서 (PR ① — 공통 기반 + 카카오)

### Task 1. 회원 쪽: 간편 로그인 회원 저장

- `SocialProvider`, `SocialAccountEntity`, `SocialAccountRepository`, `MemberEntity.createSocialMember`, `MemberService` 두 메서드
- 테스트
    - 단위: 닉네임 null·빈 값 → `"손님"`, 51자 → 50자로 자름
    - 통합(`@Tag(TestTags.INTEGRATION)`): `registerSocialCustomer` → `member`(CUSTOMER, email·password null) + `social_account` 한 쌍 저장, `findMemberIdBySocial`로 다시 찾힘. 만든 데이터는 `@AfterEach`에서 삭제

### Task 2. 인증 쪽: 쿠키 저장소·핸들러·설정

- `OAuthUserInfo`, `CookieOAuth2AuthorizationRequestRepository`, `NoOpOAuth2AuthorizedClientRepository`, 성공·실패 핸들러, `AuthService.loginSocial`, `SecurityConfig`, yml
- `AuthCookieManager`의 쿠키 생성 코드 공용화 (복사 금지)
- 테스트
    - 단위 `OAuthUserInfoTest`: 카카오 응답 Map → (KAKAO, "12345", 닉네임). 닉네임 없는 응답 → nickname null(기본값은 MemberService가 채움). 알 수 없는 registrationId → 예외
    - 단위 `CookieOAuth2AuthorizationRequestRepositoryTest`: 저장 → 같은 쿠키로 load하면 같은 `state` / 쿠키 값 한 글자 바꾸면 null / remove 후 `Max-Age=0` 쿠키 / 쿠키 길이 4000자 미만
    - 단위 `AuthServiceImplTest`(또는 기존 테스트에 추가): `registerSocialCustomer`가 `DataIntegrityViolationException`을 던지면 `findMemberIdBySocial`로 다시 찾아 토큰 발급
    - 인수(`@SpringBootTest` + MockMvc, 통합 태그): `GET /oauth2/authorization/kakao` → 302, `Location`이 `https://kauth.kakao.com/oauth/authorize?`로 시작하고 `client_id`·`state`·`redirect_uri` 포함, `Set-Cookie`에 `OAUTH2_AUTH_REQUEST`, **`JSESSIONID` 없음**
    - 단위 `OAuth2LoginSuccessHandlerTest`: `OAuth2AuthenticationToken`(kakao, 속성 Map) → `ACCESS_TOKEN`·`REFRESH_TOKEN` 쿠키 + 302 `Location: /`

### Task 3. 프론트: `/login` 화면

- 시안 수치를 그대로 옮긴다(아래 표). 공용 `Logo`(medium보다 큰 32px 글자 → `Logo`에 `size="large"` 추가: 심볼 `size-10`, 글자 `text-title-1` 또는 32/40에 맞는 기존 토큰. 없으면 globals.css 타이포 토큰 확인 후 가장 가까운 것)
- `?error=social`이면 버튼 위에 `role="alert"` 문구
- 이미 손님으로 로그인한 상태에서 `/login`에 오면? → 이번 범위 밖(손님 화면 헤더가 아직 없음). 그대로 버튼을 보여 준다

| 요소        | 시안                                              | 구현                                                                                                                               |
| ----------- | ------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| 화면        | 흰 바탕, 세로 flex, 높이 전체                     | `flex min-h-screen flex-col bg-white` / PC(`md:`)는 `bg-bg-subtle` 위 가운데 카드 `max-w-100 rounded-3xl border`                   |
| 머리 묶음   | 가운데 정렬로 남는 공간 차지, gap 12px, 좌우 24px | `flex flex-1 flex-col justify-center gap-3 px-6`                                                                                   |
| 제목        | 24/32 굵게, "간편 로그인으로<br>바로 주문해요"    | `text-title-2 font-bold` (토큰 확인)                                                                                               |
| 부제        | 16/24 `#4E5968`                                   | `text-body text-text-secondary`                                                                                                    |
| 버튼 묶음   | 좌우 24px, gap 12px                               | `flex flex-col gap-3 px-6`                                                                                                         |
| 버튼        | 높이 56px, 모서리 14px, 17px 굵게                 | `h-14 rounded-xl text-body font-bold flex items-center justify-center` (14px 모서리는 기존 토큰 중 가까운 값)                      |
| 카카오      | `#FEE500` / 글자 `#191919`                        | `bg-kakao text-kakao-text`                                                                                                         |
| 네이버      | `#03C75A` / 글자 `#191F28`                        | `bg-naver text-text-primary` (PR ②)                                                                                                |
| Google      | 흰 바탕, 1px `#D1D6DB` 테두리                     | `bg-white border border-border-strong text-text-primary` (PR ③)                                                                    |
| 약관 문구   | 13/20 `#6B7684` 가운데, 위 16px                   | `text-caption text-text-tertiary text-center pt-4 px-6`. 링크는 아직 문서가 없어 밑줄 글자만(`href` 없음 대신 `#` 금지 — `<span>`) |
| 사장님 링크 | 14px 500 `#4E5968`, 최소 높이 44px, 아래 32px     | `<Link href="/owner/login" className="min-h-11 inline-flex items-center text-label font-medium text-text-secondary">`              |

### Task 4. 문서

- ADR 0018, `docs/api/auth.md`, `docs/design/screens.md`, `.claude/rules/backend.md`

### Task 5. 확인 (Opus)

- `./gradlew build`, `./gradlew integrationTest`, `npm run build && npm run lint`
- 브라우저: `/login` → 카카오 → 동의 → `/`로 돌아옴 → `GET /api/auth/me`가 CUSTOMER·닉네임 반환. 동의 화면에서 취소 → `/login?error=social` 문구
- 개발자 도구: `JSESSIONID` 쿠키 없음, `OAUTH2_AUTH_REQUEST`는 콜백 후 삭제됨

## 8. PR ②·③ (네이버·구글)

각각 아래만 추가한다. 공통 코드는 건드리지 않는 것이 목표.

- yml registration(+ 네이버는 provider), local `redirect-uri`
- `OAuthUserInfo.from`의 switch 한 갈래 + 단위 테스트 1개
- `SOCIAL_PROVIDERS`에 한 줄 + 토큰(네이버)
- 인수 테스트: `GET /oauth2/authorization/{id}` → 제공자 인가 주소로 302
- 브라우저 확인 (네이버: 멤버 관리에 등록된 아이디, 구글: 테스트 사용자)

네이버 `application.yml`:

```yaml
registration:
    naver:
        client-id: _6ojV0TVWsuBKkIhQxBF
        client-secret: ${NAVER_CLIENT_SECRET}
        client-authentication-method: client_secret_post
        authorization-grant-type: authorization_code
        client-name: Naver
provider:
    naver:
        authorization-uri: https://nid.naver.com/oauth2.0/authorize
        token-uri: https://nid.naver.com/oauth2.0/token
        user-info-uri: https://openapi.naver.com/v1/nid/me
        user-name-attribute: response
```

구글 `application.yml` (provider는 내장):

```yaml
registration:
    google:
        client-id: 1059668781244-cmaej2t99p0jqfk3a6k04j0d5hln1anq.apps.googleusercontent.com
        client-secret: ${GOOGLE_CLIENT_SECRET}
        scope: profile
```

## 9. 이번 범위 밖

- 이미 가입한 손님이 다른 제공자를 같은 회원에 연결하기 (지금은 제공자마다 다른 회원)
- 손님 화면 헤더(로그인 상태 표시·로그아웃), 이용약관·개인정보 처리방침 문서
- 닉네임 변경, 회원 탈퇴
- 운영 도메인 `redirect-uri` (배포 작업 때)
