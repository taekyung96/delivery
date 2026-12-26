---
paths:
    - "backend/**"
---

# 백엔드 규칙 (Java 21 · Spring Boot 4)

## 네이밍

패키지 전체 소문자. 클래스 PascalCase(`~ApiController`, `~Service`, `~ServiceImpl`, `~Vo`, `~Entity`, `~Repository`, `~Mapper`). 메서드·변수 camelCase. 상수 SNAKE_CASE.

### 컨트롤러 이름

- Next.js 호출 API → `{도메인}ApiController`
- 외부 웹훅 → `{도메인}WebhookController` (예: `PaymentWebhookController`). 인증 대상 아님 — Security에서 경로 따로 열고, 토스 조회 API로 재확인한다.

### Vo 이름

| 용도           | 규칙                                           | 예                      |
| -------------- | ---------------------------------------------- | ----------------------- |
| API 요청       | `{도메인}{동작}RequestVo`                      | `OrderCreateRequestVo`  |
| API 응답       | `{도메인}{용도}ResponseVo`                     | `OrderDetailResponseVo` |
| MyBatis 결과   | `{도메인}{용도}RowVo`                          | `OwnerOrderListRowVo`   |
| 토스 요청·응답 | `Toss{동작}RequestVo` / `Toss{동작}ResponseVo` | `TossConfirmRequestVo`  |

- 동작은 동사 원형, 용도는 명사.
- 요청·응답 Vo는 분리한다.
- MyBatis 결과를 가공 없이 응답하면 `RowVo` 생략, `ResponseVo` 직접 사용.
- 토스 Vo는 `payment/vo`. 토스 응답을 그대로 노출 금지.

## 공통화

| 종류           | 위치                                    | 예               |
| -------------- | --------------------------------------- | ---------------- |
| 유틸           | `global/util/`                          | `MoneyUtils`     |
| 공통 예외·응답 | `global/exception/`, `global/response/` | `ApiResponse`    |
| 도메인 규칙    | Entity 또는 ServiceImpl 한 곳           | `order.accept()` |

- 유틸: `{대상}Utils`, `private` 생성자 + `static` 메서드.
- 비즈니스 규칙은 util 금지. Entity·ServiceImpl 한 곳에 두고, 타 도메인은 Service 인터페이스로 호출.
- MyBatis 반복 SQL은 `<sql id>` + `<include>`.

## 코드값 (ADR 0005)

| 종류        | 관리 위치                | 예              |
| ----------- | ------------------------ | --------------- |
| 로직 상태값 | Java enum (단일 출처)    | `OrderStatus`   |
| 표시 코드값 | DB `code_group` / `code` | `CANCEL_REASON` |

- enum에 화면 라벨 포함 (예: `PAID("결제 완료")`).
- `GET /api/codes/{그룹}` → `{ code, label }`. 그룹명은 `ORDER_STATUS`처럼 대문자 snake_case.
- 로직값은 DB 코드 테이블로 이동 금지.
- enum 필드는 `@Enumerated(EnumType.STRING)` (`ORDINAL` 금지).

## 다중 WAS 대비 (ADR 0007)

- 서버 메모리(static 필드, 인스턴스 Map, 로컬 캐시)에 상태 저장 금지. 상태는 DB.
- `HttpSession` 금지. 간편 로그인 임시 상태도 쿠키 저장소.
- 업로드 파일은 마운트된 서버 경로(`file.local-path`)에 저장 (ADR 0008).
- `@Scheduled`는 ShedLock(`@SchedulerLock`) 필수. 의존성 `shedlock-spring`·`shedlock-provider-jdbc-template` + `@EnableSchedulerLock`은 첫 `@Scheduled`와 함께 추가. 테이블 `tb_shedlock`은 이미 있음 — LockProvider에 테이블 이름 `tb_shedlock`을 지정한다.
- 동시 변경 `@Version`, 중복 요청은 멱등 키 + DB unique 제약. `synchronized` 금지.

## 첨부파일 (ADR 0008)

- 업로드·조회는 `file` 도메인 하나. 타 도메인은 `FileService`와 `file_group_id`만 사용.
- 저장은 `FileStorage` 인터페이스 경유. 구현체는 `LocalFileStorage`, 선택은 `file.storage` 설정값.
- 경로는 yml `file.local-path`에서 읽는다. 코드 직접 기재 금지.
- 파일명 UUID, 원본명은 암호화 저장(`attach_file.original_name_enc`, ADR 0010). 하위 폴더 `{용도}/{yyyy}/{MM}/` (예: `menu/2026/12/{uuid}.jpg`).
- 검증: 확장자가 아닌 **파일 내용**으로 형식(jpg/png/webp) 확인, 5MB 이하.
- 이미지는 `GET /api/files/{id}`. 가게·메뉴 사진은 비로그인 조회 허용.
- 삭제는 `use_yn=N` 처리 + 실제 삭제는 예약 작업.

## 암호화 (ADR 0010)

- 개인정보(이메일, 배송지 주소·연락처, 원본 파일명)는 앱에서 **AES-256-GCM** 암호화. pgcrypto 금지.
- 공용 코드: `global/util/CryptoUtils`(암호화·복호화·HMAC), `global/crypto/EncryptConverter`(`@Convert`로 적용하는 JPA 컨버터). 별도 구현 금지.
- 매번 무작위 IV 생성. 저장 형식 `v1:` + base64(IV + 암호문).
- 검색용은 `~_hash`(HMAC-SHA256) 컬럼끼리 비교. 이메일은 `trim()` + 소문자 정규화 후 해시. 키는 `CryptoProperties`가 관리(유틸은 키 미보관).
- 암호화 키·HMAC 키는 별도 키, `CRYPTO_ENCRYPT_KEY`·`CRYPTO_HMAC_KEY` 환경 변수만 사용. 두 키가 같거나 base64 32바이트가 아니면 기동 거부. 설정 레코드는 `toString()` 마스킹.
- 복호화값·키는 로그 금지. 화면 노출은 `MaskingUtils` 경유(예: `010-****-5678`).
- 사장님: 배송지 전체 노출, 주문 `COMPLETED`/`CANCELED` 후 마스킹. 연락처는 항상 마스킹. 손님 본인: 마스킹 노출.

## 프로파일 (ADR 0009, 0015)

- 프로파일 4개: `local`/`dev`/`stg`/`prod`. 공통 `application.yml`, 환경별 `application-{프로파일}.yml`. 기본값 `local`은 `backend/config/application.yml`에만 둔다(jar 제외, ADR 0044).
- **비밀값만** `${환경변수}`: `DB_PASSWORD`, 토스 시크릿 키, JWT 서명 키, `CRYPTO_ENCRYPT_KEY`·`CRYPTO_HMAC_KEY`, OAuth 시크릿.
- 비밀 아닌 값(DB 주소·사용자명, 파일 경로)은 `application-{프로파일}.yml`에 직접.
- 구현체 선택은 `@Profile` 금지, 설정값(`file.storage` 등) + `@ConditionalOnProperty`.
- `stg`·`prod`: `spring.flyway.clean-disabled: true`.

## 인증 (ADR 0006, 0016, 0020)

- 인증 코드는 `auth` 도메인: `AuthApiController`(로그인·재발급·로그아웃), OAuth2 성공 핸들러, JWT 발급·검증.
- 손님: 간편 로그인(카카오·네이버·구글). 사장님·운영자: 이메일 + 비밀번호.
- JWT는 jjwt. `auth/jwt/JwtAuthenticationFilter`(`OncePerRequestFilter`)가 쿠키 → `Authorization: Bearer` 순으로 읽는다. 필터는 빈 등록 금지, `SecurityConfig`에서만 등록.
- Access 30분·Refresh 14일, 둘 다 HttpOnly·Secure·SameSite=Lax 쿠키. Refresh `Path=/api/auth` (ADR 0016).
- CSRF `csrf.spa()`(`XSRF-TOKEN` 쿠키 → `X-XSRF-TOKEN` 헤더). GET은 데이터 변경 금지.
- Refresh는 해시 저장 + 재발급마다 교체. 재사용 감지·10초 유예·전체 폐기 조건은 `docs/api/auth.md` §6, ADR 0016 ⑤ 참조.
- 401·403은 `SecurityConfig`→`HandlerExceptionResolver`→`GlobalExceptionHandler`. CSRF 실패는 `CSRF_INVALID`(403), 권한 부족은 `FORBIDDEN`(403)으로 구분.
- 간편 로그인은 `tb_social_account.(provider, provider_user_id)`로 식별, 이메일 병합 금지. 이메일 로그인은 `tb_user.user_email_hash`로 조회.
- 간편 로그인(ADR 0018): 인가 요청은 `CookieOAuth2AuthorizationRequestRepository`(AES-GCM 암호화 쿠키, 복호화 통과 후에만 역직렬화), 인가된 클라이언트는 `NoOpOAuth2AuthorizedClientRepository`(저장 안 함). 받는 정보는 고유 ID·닉네임만, 고유 ID 없으면 거부. 제공자 추가는 yml + `OAuthUserInfo.from` 분기 + 테스트만.
- `AuthServiceImpl.login`은 BCrypt 비교 중 트랜잭션 금지.
- JWT 서명 키·OAuth 시크릿은 환경 변수만. 토큰 원문 로그 금지.
- 비밀번호는 UTF-8 72바이트 초과 시 400 (글자 수가 아닌 **바이트 수**로 검증).
- 비밀번호 규칙 검사는 `global/util/PasswordPolicy` 한 곳(프론트 `passwordPolicy.ts`와 같은 규칙). 새 비밀번호를 받는 곳은 모두 `UserService.changePasswordChecked`를 거친다(재사용·흔한 비밀번호 검사 포함).
- 로그인 잠금은 `tb_user_login_history`에서 계산한다(실패 횟수 컬럼 금지). 실패 횟수 확인과 기록은 `LoginLockPolicy`의 별도 트랜잭션(이메일별 DB 잠금) 안에서만 한다(ADR 0049). 가입 여부가 드러나는 분기(없는 이메일만 다른 응답·시간)를 만들지 않는다.
- 비밀번호·계정 상태를 바꾸면 `credentials_changed_at` 갱신 + `revokeAllTokens`. 비밀번호 변경이 필요한 계정이 쓸 수 있는 API는 `PasswordChangeRequiredFilter`의 허용 목록에만 추가한다.
- 설정 링크 토큰·메일 링크는 로그·발송 이력에 남기지 않는다. 메일 제목·본문은 `tb_mail_template`에서 읽고 코드에 두지 않는다.

## 로깅·보안

- `System.out.println` 금지. `@Slf4j` + `log`, `{}` 치환자, `log.error(msg, e)`.
- 비밀번호는 `BCryptPasswordEncoder`.
- **엑셀 등 데이터 파일을 내려줄 때마다 기록을 남긴다 (2026-12-25 사용자 결정)**: 누가·언제·IP·무엇을·조건·건수. 기록에 실패하면 파일도 주지 않는다(같은 트랜잭션). 검색어는 내용 대신 있었는지만 적는다. 운영자는 `AdminAuditService`, 사장님은 `OwnerDownloadLogService`를 쓴다. 파일은 `ExcelUtils`로 만든다. 빈 양식은 남기지 않는다.

## 패키지 구조

도메인 먼저, 그 안에 `controller / service(인터페이스) / service/impl(@Transactional) / repository(JPA) / mapper(MyBatis, 조회 전용) / entity / vo`. 공용: `global/{response,exception,config,crypto,util}`, `code`(`/api/codes`), `file`(`/api/files`).

- MyBatis XML: `resources/mapper/{도메인}/{도메인}Mapper.xml`.
- 타 도메인 Repository·Mapper 직접 호출 금지. **Service 인터페이스**로만 접근.

## JPA + MyBatis

- 쓰기(INSERT/UPDATE/DELETE)는 **JPA만**. Mapper XML은 `<select>`만.
- `@Transactional`은 ServiceImpl에만.
- 조회 전용 메서드는 `@Transactional(readOnly = true)`.
- 같은 트랜잭션에서 JPA 변경 후 Mapper 조회 시, 조회 전 `flush()` 호출.

## Entity

- 클래스명 `{이름}Entity` + `@Table` 지정 (테이블 이름 규칙은 `db.md`).
- 상태 변경은 **Entity 메서드로만**.
    ```java
    // ⭕
    order.accept();
    // ❌
    order.setStatus(OrderStatus.ACCEPTED);
    ```
- `@Setter` 금지.
- Controller 응답에 Entity 직접 노출 금지, `vo`로 변환.
- 동시 변경 가능 Entity(주문·결제)는 `@Version`(낙관적 락).

## API

- `/api/**` → `CUSTOMER`(가게·메뉴 조회는 비로그인 허용). `/api/owner/**` → `OWNER`(본인 가게인지 서비스에서 확인). `/api/admin/**` → `ADMIN`.
- 응답은 `global/response/ApiResponse`로 감싼다.
- 예외는 `global/exception/GlobalExceptionHandler` 단일 처리. **컨트롤러 개별 try-catch 금지.**
- 요청 vo는 `@Valid`로 검증.

## 테스트

- 단위(Entity 상태 전이, 금액 계산, `@WebMvcTest`): DB 불필요, `./gradlew build`.
- 통합(`@SpringBootTest`, Mapper, 동시성, Flyway): DB 필요, `@Tag(TestTags.INTEGRATION)`(상수 `support/TestTags` 사용) 필수, `./gradlew integrationTest`.
- `@Disabled` 금지 — DB 필요하면 통합으로 분류.
- 결제·주문 상태 변경 로직은 테스트 필수. Entity 전이는 허용·차단 전이 모두 검증.
- 동시성(취소·수락 경합 등)은 멀티스레드 통합 테스트로 검증.
- 테스트는 단위(도메인 규칙·유틸) → 슬라이스(`@WebMvcTest`) → 통합(실 DB) → 인수(HTTP 흐름 단위, 예: 로그인→재발급→로그아웃)로 계층화. API 1:1 생성 금지.
- 커밋·동시성 검증 테스트는 `@Transactional` 금지, 생성 데이터는 `@AfterEach`에서 정리.

## 로컬·테스트 데이터 (ADR 0017)

- 로컬 샘플 데이터는 `ApplicationRunner` + `@ConditionalOnProperty`(`app.seed.local-sample.enabled`, `local`만 `true`)로 생성. 예: `user/initializer/LocalSampleDataInitializer`.
- 암호화 컬럼(`~_enc`·`~_hash`) 데이터는 SQL·Flyway로 넣지 않는다.
- JUnit은 데이터 생성 도구로 쓰지 않는다. 테스트는 검증만, 생성 데이터는 롤백·삭제.
- 초기화 코드는 멱등(이미 있으면 통과, unique 위반은 "이미 있음" 처리) — 여러 WAS 동시 실행 대비.
- 토스 API는 테스트에서 대역(mock)으로 대체. 실연동은 테스트 키로 수동 확인.
