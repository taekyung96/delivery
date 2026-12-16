---
paths:
    - "backend/**"
---

# 백엔드 규칙 (Java 21 · Spring Boot 4)

## 네이밍

| 대상             | 규칙                                                                                                  |
| ---------------- | ----------------------------------------------------------------------------------------------------- |
| Java 패키지      | 전체 소문자                                                                                           |
| Java 클래스      | PascalCase — `~ApiController`, `~Service`, `~ServiceImpl`, `~Vo`, `~Entity`, `~Repository`, `~Mapper` |
| Java 메서드·변수 | camelCase                                                                                             |
| Java 상수        | SNAKE_CASE                                                                                            |

### 컨트롤러 이름

| 대상                        | 규칙                        | 예                                           |
| --------------------------- | --------------------------- | -------------------------------------------- |
| Next.js가 호출하는 API      | `{도메인}ApiController`     | `OrderApiController`, `PaymentApiController` |
| 외부 시스템이 호출하는 웹훅 | `{도메인}WebhookController` | `PaymentWebhookController` (토스가 호출)     |

- 웹훅 컨트롤러는 로그인 인증 대상이 아니므로 Security 설정에서 경로를 따로 열고, 요청 내용은 토스 조회 API로 다시 확인한다.

### Vo 이름

| 용도               | 규칙                                           | 예                                                                        |
| ------------------ | ---------------------------------------------- | ------------------------------------------------------------------------- |
| API 요청           | `{도메인}{동작}RequestVo`                      | `OrderCreateRequestVo`, `OrderCancelRequestVo`, `PaymentConfirmRequestVo` |
| API 응답           | `{도메인}{용도}ResponseVo`                     | `OrderDetailResponseVo`, `OrderSummaryResponseVo`                         |
| MyBatis 조회 결과  | `{도메인}{용도}RowVo`                          | `OwnerOrderListRowVo`, `SalesDailyRowVo`                                  |
| 토스 API 요청·응답 | `Toss{동작}RequestVo` / `Toss{동작}ResponseVo` | `TossConfirmRequestVo`, `TossCancelResponseVo`                            |

- 동작은 동사 원형(`Create`, `Cancel`, `Confirm`), 용도는 명사(`Detail`, `Summary`, `List`)로 쓴다.
- 요청 Vo와 응답 Vo는 같은 필드라도 따로 만든다. 하나를 같이 쓰면 응답에 넣으면 안 되는 값이 섞인다.
- MyBatis 조회 결과를 가공 없이 그대로 응답할 수 있으면 `RowVo`를 따로 만들지 않고 `ResponseVo`로 바로 받는다.
- 토스 Vo는 `payment/vo`에 두고, 토스 응답을 그대로 우리 API 응답으로 내보내지 않는다.

## 공통화

| 종류                               | 위치                                            | 예                                                |
| ---------------------------------- | ----------------------------------------------- | ------------------------------------------------- |
| 도메인과 무관한 유틸               | `global/util/`                                  | `MoneyUtils`, `DateTimeUtils`, `OrderNoGenerator` |
| 공통 예외·응답                     | `global/exception/`, `global/response/`         | `BusinessException`, `ApiResponse`                |
| 도메인 규칙 (금액 계산, 상태 전이) | 해당 도메인의 Entity 또는 ServiceImpl **한 곳** | `OrderEntity.calculateTotal()`, `order.accept()`  |

- 유틸 클래스 이름은 `{대상}Utils`, `private` 생성자 + `static` 메서드로 만든다.
- 금액 계산·상태 전이 같은 비즈니스 규칙은 util로 빼지 않는다. 그 규칙을 가진 Entity·ServiceImpl 한 곳에 두고, 다른 도메인은 Service 인터페이스로 호출한다.
- MyBatis에서 반복되는 SQL 조각은 `<sql id>` + `<include>`로 공통화한다.

## 코드값 (ADR 0005)

| 종류               | 관리 위치                | 예                                                 |
| ------------------ | ------------------------ | -------------------------------------------------- |
| 로직이 걸린 상태값 | Java enum (단일 출처)    | `OrderStatus`, `PaymentStatus`, `MemberRole`       |
| 표시만 하는 코드값 | DB `code_group` / `code` | `CANCEL_REASON`, `REJECT_REASON`, `STORE_CATEGORY` |

- 상태 enum에는 화면 라벨을 함께 둔다.
    ```java
    /** 주문 상태. 라벨은 /api/codes 로 화면에 내려준다. */
    public enum OrderStatus {
        PAYMENT_PENDING("결제 대기"),
        PAID("결제 완료");

        private final String label;
        // ...
    }
    ```
- 두 종류 모두 `code` 도메인의 `CodeApiController`가 `GET /api/codes/{그룹}`으로 `{ code, label }` 목록을 내려준다. enum 그룹 이름은 `ORDER_STATUS`처럼 대문자 snake_case로 한다.
- 로직이 걸린 값을 DB 코드 테이블로 옮기지 않는다. DB에만 있고 enum에 없는 값이 저장되면 조회 시 변환 오류가 난다.
- Entity의 enum 필드는 `@Enumerated(EnumType.STRING)`으로 저장한다. 순서 번호(`ORDINAL`)로 저장하면 값 순서가 바뀔 때 데이터가 어긋난다.

## 다중 WAS 대비 (ADR 0007)

WAS는 Docker 컨테이너로 2대 이상 띄워 로드 밸런싱한다. 어느 WAS로 요청이 가도 같은 결과가 나와야 한다.

- 서버 메모리(static 필드, 인스턴스 Map, 로컬 캐시)에 로그인·주문·작업 상태를 저장하지 않는다. 상태는 DB에 둔다.
- `HttpSession`을 쓰지 않는다. 간편 로그인 도중의 임시 상태도 쿠키 기반 저장소로 처리한다.
- 업로드 파일은 컨테이너 내부가 아니라 **마운트된 서버 경로**(`file.local-path`)에 저장한다. WAS가 여러 서버로 나뉘면 NAS를 같은 경로로 마운트한다. (ADR 0008)
- `@Scheduled` 작업에는 반드시 ShedLock(`@SchedulerLock`)을 붙여 한 WAS에서만 실행되게 한다.
    ```java
    @Scheduled(fixedDelay = 60_000)
    @SchedulerLock(name = "expirePendingOrders", lockAtMostFor = "PT5M")
    public void expirePendingOrders() { ... }
    ```
- 동시 변경은 `@Version`, 중복 요청은 멱등 키 + DB unique 제약으로 막는다. `synchronized` 같은 JVM 안의 잠금은 다른 WAS에 효과가 없으므로 동시성 제어 수단으로 쓰지 않는다.

## 첨부파일 (ADR 0008)

- 업로드·조회는 공용 `file` 도메인 하나로 처리한다. 다른 도메인은 `FileService`와 `file_group_id`만 사용한다.
- 저장은 `FileStorage` 인터페이스를 거친다. 지금 구현체는 `LocalFileStorage`(서버 경로 저장) 하나이고, 어떤 구현체를 쓸지는 `file.storage` 설정값으로 정한다.
- 저장 경로는 yml의 `file.local-path`에서 읽는다. 코드에 경로를 직접 쓰지 않는다.
- 저장 파일명은 UUID로 바꾸고, 원본 파일명은 DB(`attach_file.original_name_enc`)에 **암호화해서** 둔다 (ADR 0010). 하위 폴더는 `{용도}/{yyyy}/{MM}/`로 나눈다 (예: `menu/2026/12/{uuid}.jpg`).
- 업로드 검증: 허용 형식(jpg, png, webp)인지 **확장자가 아니라 파일 내용**으로 확인하고, 크기 제한(5MB)을 넘으면 거부한다.
- 이미지는 `GET /api/files/{id}`로 내려준다. 가게·메뉴 사진은 공개 이미지라 로그인 없이 조회할 수 있다.
- 파일을 삭제할 때는 `use_yn`을 `N`으로 바꾸고, 실제 파일 삭제는 예약 작업으로 처리한다.

## 암호화 (ADR 0010)

- 개인정보 컬럼(이메일, 배송지 주소·연락처, 원본 파일명)은 앱에서 **AES-256-GCM**으로 암호화해 저장한다. DB 함수(pgcrypto)로 암호화하지 않는다.
- 공용 코드: `global/util/CryptoUtils`(암호화·복호화·HMAC), `global/crypto/EncryptConverter`(JPA 컨버터). 암호화 코드를 다른 곳에 따로 만들지 않는다.
    ```java
    @Convert(converter = EncryptConverter.class)
    @Column(name = "receiver_phone_enc")
    private String receiverPhone;
    ```
- 암호화할 때마다 무작위 IV를 만든다. 저장 형식은 `v1:` + base64(IV + 암호문)이다.
- 검색이 필요한 값은 `~_hash` 컬럼에 HMAC-SHA256을 저장하고 해시끼리 비교한다. 이메일은 해시 전에 `trim()` + 소문자로 정규화한다.
    ```java
    memberRepository.findByEmailHash(CryptoUtils.hmac(EmailUtils.normalize(inputEmail), cryptoProperties.hmacKeyBytes()));
    ```
    키는 `global/crypto/CryptoProperties`가 읽어 넘긴다(유틸 자체는 키를 보관하지 않는다).
- 암호화 키와 HMAC 키는 서로 다른 키를 쓰고, 환경 변수 `CRYPTO_ENCRYPT_KEY`, `CRYPTO_HMAC_KEY`로만 읽는다. 둘이 같거나, base64로 인코딩한 32바이트가 아니면 `CryptoProperties`가 기동을 거부한다. 키·비밀번호를 담는 설정 레코드는 `toString()`에서 값을 가린다.
- 복호화한 개인정보와 키는 로그에 남기지 않는다. 화면에 보여 줄 때는 마스킹 유틸(`MaskingUtils`)을 거친다 (예: `010-****-5678`).
- 사장님에게는 배달을 위해 배송지 **전체**를 보여 주되, 주문이 조리 완료(`COMPLETED`)·취소(`CANCELED`)되면 API가 마스킹해서 내려준다. 연락처는 항상 마스킹한다. 손님 본인에게는 자기 주문의 배송지·연락처를 마스킹해서 보여 준다.

## 프로파일 (ADR 0009)

- 프로파일은 `local`, `dev`, `stg`, `prod` 4개. 공통 값은 `application.yml`, 환경별 값은 `application-{프로파일}.yml`
- **비밀값만** `${환경변수}`로 넣는다: DB 비밀번호, 토스 시크릿 키, JWT 서명 키, 암호화·HMAC 키, OAuth 클라이언트 시크릿. (ADR 0015)
- 비밀값이 아닌 환경별 값(DB 주소·사용자명, 파일 저장 경로 등)은 `application-{프로파일}.yml`에 직접 쓴다.
- 환경별 구현체 선택은 `@Profile`이 아니라 설정값(`file.storage` 등) + `@ConditionalOnProperty`로 한다.
- `stg`, `prod`는 `spring.flyway.clean-disabled: true`

## 인증 (ADR 0006, 0016)

- 인증 코드는 `auth` 도메인에 둔다: `AuthApiController`(로그인·재발급·로그아웃), OAuth2 성공 핸들러, JWT 발급·검증
- 손님은 간편 로그인(카카오·네이버·구글), 사장님·운영자는 이메일 + 비밀번호
- JWT는 jjwt로 발급·검증하고, `auth/jwt/JwtAuthenticationFilter`(`OncePerRequestFilter`)가 쿠키 → `Authorization: Bearer` 헤더 순으로 읽는다. 필터는 빈으로 만들지 않고 `SecurityConfig`에서만 등록한다.
- Access 토큰 30분, Refresh 토큰 14일. 둘 다 HttpOnly·Secure·SameSite=Lax 쿠키로 내려주고, Refresh 쿠키의 `Path`는 `/api/auth`로 제한한다(로그아웃도 Refresh 토큰을 받아 폐기해야 해서 `/api/auth/refresh`보다 넓다, ADR 0016).
- 쿠키 인증이라 CSRF를 켠다(`csrf.spa()`: `XSRF-TOKEN` 쿠키 → `X-XSRF-TOKEN` 헤더). GET 요청은 데이터를 바꾸지 않는다.
- Refresh 토큰은 원문이 아니라 해시를 `refresh_token`에 저장한다. 재발급할 때마다 교체하고, 이미 교체된 토큰이 다시 오면 그 회원의 Refresh 토큰을 모두 폐기한다.
- Refresh 토큰 재발급은 `UPDATE ... WHERE id = ? AND is_revoked = false`의 변경 행 수로 판정한다(0이면 재사용 → 전체 폐기). 단, 방금 교체된 토큰이 **10초 유예** 안에 다시 오면 여러 탭의 동시 재발급으로 보고 401만 돌려주고 전체 폐기는 하지 않는다.
- 401·403 응답은 `SecurityConfig`가 `HandlerExceptionResolver`로 넘겨 `GlobalExceptionHandler`가 만든다. CSRF 검증 실패는 `CSRF_INVALID`(403)로 권한 부족(`FORBIDDEN`)과 구분한다.
- 간편 로그인 회원은 `social_account.(provider, provider_user_id)`로 식별한다. 이메일이 같다고 다른 회원과 합치지 않는다. 사장님·운영자의 이메일 로그인은 `member.email_hash`로 찾는다.
- `AuthServiceImpl.login`은 비밀번호 비교(BCrypt) 동안 트랜잭션을 걸지 않는다. BCrypt 연산은 느린데, 트랜잭션 안에서 하면 그만큼 DB 커넥션을 오래 쥐게 된다.
- JWT 서명 키와 OAuth 클라이언트 시크릿은 환경 변수로만 읽는다. 토큰 원문은 로그에 남기지 않는다.

## 로깅·보안

- `System.out.println` 금지. `@Slf4j` + `log`, 문자열 결합(`+`) 대신 `{}` 치환자, 예외는 `log.error(msg, e)`로 예외 객체 포함
- 비밀번호는 `BCryptPasswordEncoder` 단방향 암호화

## 패키지 구조 — 도메인 먼저, 그 안에 계층

```
com.delivery
├── order
│   ├── controller   # OrderApiController
│   ├── service      # OrderService (인터페이스)
│   │   └── impl     # OrderServiceImpl (@Transactional)
│   ├── repository   # OrderRepository (JPA)
│   ├── mapper       # OrderMapper (MyBatis, 조회 전용)
│   ├── entity       # OrderEntity, OrderItemEntity
│   └── vo           # 요청·응답·조회 결과 객체
├── payment
├── store
├── member
├── code             # 공통코드 조회 (/api/codes)
├── file             # 첨부파일 업로드·조회 (/api/files), 공용
└── global
    ├── response     # ApiResponse (공통 응답)
    ├── exception    # GlobalExceptionHandler, 비즈니스 예외
    ├── config       # Security, MyBatis 등 설정
    ├── crypto       # EncryptConverter (개인정보 암호화)
    └── util         # 도메인과 무관한 공용 유틸
```

- MyBatis XML 위치: `resources/mapper/{도메인}/{도메인}Mapper.xml`
- 다른 도메인의 Repository·Mapper를 직접 부르지 않는다. 다른 도메인의 **Service 인터페이스**를 통해 접근한다.

## JPA + MyBatis

- **쓰기(INSERT/UPDATE/DELETE)는 JPA만** 사용한다. Mapper XML에는 `<select>`만 둔다.
- `@Transactional`은 ServiceImpl에만 붙인다. Controller·Repository·Mapper에는 붙이지 않는다.
- 조회만 하는 메서드는 `@Transactional(readOnly = true)`를 붙인다.
- 같은 트랜잭션에서 JPA로 변경한 뒤 Mapper로 조회하면, 조회 전에 `flush()`(JPA가 모아 둔 변경을 DB에 즉시 반영)를 호출한다.

## Entity

- 클래스 이름은 `{이름}Entity`, 테이블은 `@Table`로 지정한다. (테이블 이름 규칙은 `db.md`)
    ```java
    @Entity
    @Table(name = "customer_order")
    public class OrderEntity { ... }
    ```
- 상태 변경은 **Entity 메서드로만** 한다. 서비스에서 setter로 상태를 직접 바꾸지 않는다.
    ```java
    // ⭕ 허용되지 않는 전이는 Entity 안에서 예외를 던진다
    order.accept();
    // ❌
    order.setStatus(OrderStatus.ACCEPTED);
    ```
- Entity에 `@Setter`를 붙이지 않는다.
- Entity를 Controller 응답으로 그대로 내보내지 않는다. 반드시 `vo`로 변환한다.
- 동시 변경 가능성이 있는 Entity(주문·결제)는 `@Version`(낙관적 락: 저장 시 버전이 바뀌었으면 실패시키는 방식)을 둔다.

## API

- URL과 권한은 역할별로 나눈다. 권한 검사는 Spring Security에서 URL 단위로 한다.

    | 경로            | 역할                                             |
    | --------------- | ------------------------------------------------ |
    | `/api/**`       | `CUSTOMER` (가게·메뉴 조회는 비로그인 허용)      |
    | `/api/owner/**` | `OWNER` — 본인 가게 데이터인지도 서비스에서 확인 |
    | `/api/admin/**` | `ADMIN`                                          |

- 응답은 `global/response/ApiResponse`로 감싼다.
- 예외는 `global/exception/GlobalExceptionHandler` 한 곳에서 처리한다. **컨트롤러에서 개별 try-catch를 쓰지 않는다.**
- 요청 vo는 `@Valid`로 검증한다.

## 테스트

| 종류                                                              | DB     | 표시                         | 실행                                     |
| ----------------------------------------------------------------- | ------ | ---------------------------- | ---------------------------------------- |
| 단위 테스트 (Entity 상태 전이, 금액 계산, `@WebMvcTest` 컨트롤러) | 불필요 | 없음                         | `./gradlew build` (평소)                 |
| 통합 테스트 (`@SpringBootTest`, Mapper 쿼리, 동시성, Flyway)      | 필요   | `@Tag(TestTags.INTEGRATION)` | `./gradlew integrationTest` (DB 실행 후) |

- DB에 접속하는 테스트에는 반드시 `@Tag(TestTags.INTEGRATION)`을 붙인다. 빠뜨리면 평소 `build`가 DB 없이 실패한다.
- 태그 문자열을 직접 쓰지 않고 `support/TestTags` 상수를 쓴다.
- 테스트를 `@Disabled`로 꺼서 넘어가지 않는다. DB가 필요하면 통합 테스트로 분류한다.

- 결제·주문 상태 변경 로직은 테스트 없이 머지하지 않는다.
- Entity 상태 전이는 단위 테스트로 **허용되는 전이와 막혀야 하는 전이**를 모두 검증한다.
- 동시성(취소와 수락이 겹치는 경우 등)은 여러 스레드로 같은 주문을 동시에 변경하는 통합 테스트로 검증한다.
- 테스트는 API마다 1:1로 만들지 않고 층으로 나눈다: 단위(도메인 규칙·유틸) → 슬라이스(`@WebMvcTest`) → 통합(실제 DB) → 인수(HTTP로 사용자 흐름 단위, 예: 로그인 → 재발급 → 로그아웃). 인수 테스트는 중요한 시나리오마다 둔다.
- 트랜잭션 커밋·동시성을 검증하는 테스트는 `@Transactional`을 붙이지 않는다(테스트 트랜잭션에 합류하면 커밋이 일어나지 않는다). 만든 데이터는 `@AfterEach`에서 지운다.

## 로컬·테스트 데이터 (ADR 0017)

- 로컬 확인용 샘플 데이터(테스트 사장님 계정 등)는 **설정값으로 켜는 초기화 코드**(`ApplicationRunner` + `@ConditionalOnProperty`)로 만든다. `application-local.yml`에서만 켜고 다른 프로파일은 기본값 `false`. 예: `member/initializer/LocalSampleDataInitializer`(`app.seed.local-sample.enabled`).
- 암호화 컬럼(`~_enc`·`~_hash`)이 있는 데이터는 SQL·Flyway로 넣지 않는다. 키가 앱에만 있어 올바른 값을 만들 수 없다.
- JUnit 테스트를 데이터 생성 도구로 쓰지 않는다. 테스트는 검증만 하고, 만든 데이터는 롤백하거나 지운다.
- 초기화 코드는 여러 번·여러 WAS에서 동시에 실행돼도 같은 결과여야 한다(이미 있으면 넘어가기, 유니크 제약 위반은 "이미 있음"으로 처리).
- 토스 API는 테스트에서 실제로 호출하지 않고 대역(가짜 응답을 돌려주는 객체)으로 바꾼다. 실제 연동 확인은 테스트 키로 수동 확인한다.
