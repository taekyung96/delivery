# 배달 주문·결제 사이드 프로젝트

## 1. 목표

"주문 → 결제 → 가게 수락 → 취소·환불" 흐름 하나를 제대로 만든다.

- 결제는 토스페이먼츠 **테스트 키**를 사용 (실제 결제 없음)
- 미정: 포트폴리오·공부용인지, 실제 서비스 운영까지 할지

## 2. 1차 범위

| 구분   | 기능                                                                          |
| ------ | ----------------------------------------------------------------------------- |
| 손님   | 가게·메뉴 조회, 장바구니, 주문, 결제, 내 정보(닉네임·배송지, ADR 0042), 리뷰(ADR 0043), 약관·탈퇴(ADR 0047) |
| 사장님 | 주문 수락·거절, 조리 상태 변경, 가게 관리(영업 켜기·끄기, 대표 사진), 메뉴 관리(등록·수정·사진·품절), 홈·매출 현황·정산 금액 조회(ADR 0029) |
| 운영자 | 1차: `ADMIN` 역할과 `/api/admin/**` 권한 검사만 준비                          |
| 운영자 | 2차: 전체 주문·결제 조회, 환불 실패 목록과 재시도                             |
| 제외   | 라이더 배차, 지도, 쿠폰, 실제 정산 지급, 가게 승인·정지, 회원 관리, 운영자 통계 |

### 화면과 API 구분

| 사용자 | 화면 (Next.js) | API (Spring Boot) | 역할       |
| ------ | -------------- | ----------------- | ---------- |
| 손님   | `/`            | `/api/**`         | `CUSTOMER` |
| 사장님 | `/owner/**`    | `/api/owner/**`   | `OWNER`    |
| 운영자 | `/admin/**`    | `/api/admin/**`   | `ADMIN`    |

- 화면을 숨기는 것만으로는 막히지 않는다. 권한 검사는 Spring Security(로그인·권한 검사 모듈)에서 API 경로별로 한다.
- 운영자 계정은 회원가입으로 만들지 않고 초기 데이터로 넣는다.
- 운영자 화면은 결제 실패 처리(§8)의 결과를 확인하고 재처리하는 용도로 쓴다.

### 로그인 (ADR 0006)

| 사용자        | 로그인 방식                        |
| ------------- | ---------------------------------- |
| 손님          | 간편 로그인 — 카카오, 네이버, 구글 |
| 사장님·운영자 | 이메일 + 비밀번호                  |

- 로그인 처리는 Spring Boot에서 한다 (Spring Security + OAuth2 Client).
- 로그인 유지는 JWT **Access 토큰(30분) + Refresh 토큰(14일)** 방식이다.
- 두 토큰 모두 HttpOnly·Secure·SameSite=Lax 쿠키로 내려준다. 브라우저 자바스크립트와 localStorage에는 토큰을 두지 않는다.
- Refresh 토큰은 DB(`refresh_token`)에 해시로 저장하고, 재발급할 때마다 새 토큰으로 교체한다(로테이션). 로그아웃하면 폐기한다.
- Nginx로 Next.js와 Spring을 같은 도메인에 묶는다: `/api/`, `/oauth2/`, `/login/oauth2/` → Spring, 나머지 → Next.js

## 3. 기술 스택 (3티어)

```
[프레젠테이션]        [애플리케이션]          [데이터]
   Next.js    ──REST──▶   Spring Boot   ──▶   PostgreSQL
                          (JPA + MyBatis)
                               │
                               ▼
                       토스페이먼츠 API
```

- 비즈니스 로직, 금액 계산, DB 접근은 Spring Boot에만 둔다.
- Next.js는 화면을 담당하고 DB에 직접 접속하지 않는다.
- 토스 시크릿 키는 Spring Boot에만 보관한다.
- 마이크로서비스로 나누지 않는다. 배포는 WEB 서버와 WAS 서버를 분리한다 (ADR 0007).

### 배포 구성 (ADR 0007)

```
                 [외부망 / DMZ]                          [내부망]
 브라우저 ──HTTPS──▶ WEB 서버                    WAS 서버
 토스·카카오 콜백    ├─ Nginx (SSL, 리버스 프록시) ──▶ Spring Boot (Docker)──▶ PostgreSQL
                    └─ Next.js (Node 서버)  ──────▶      │
                                                         └──▶ 토스·카카오·네이버·구글 API (아웃바운드)
```

| 서버 | 위치        | 올라가는 것             | 외부 접근                                        |
| ---- | ----------- | ----------------------- | ------------------------------------------------ |
| WEB  | 외부망(DMZ) | Nginx, Next.js          | 443만 공개                                       |
| WAS  | 내부망      | Spring Boot, PostgreSQL | WEB 서버 IP에서 8080만 허용, DB는 WAS 내부에서만 |

- Nginx 라우팅: `/api/`, `/oauth2/`, `/login/oauth2/` → WAS, 나머지 → Next.js. 토스 웹훅도 `/api/` 경로로 들어온다.
- Next.js 서버 컴포넌트는 WAS 내부 주소로 직접 호출한다. 브라우저 요청은 Nginx를 거친다.
- WAS는 내부망이지만 토스·간편 로그인 API를 호출해야 하므로 **외부로 나가는 통신(아웃바운드)은 열어야 한다.**
- Spring은 프록시 뒤에 있으므로 `X-Forwarded-*` 헤더를 신뢰하게 설정한다. 안 하면 OAuth 콜백 주소가 `http://내부IP`로 만들어진다.

## 4. JPA + MyBatis 하이브리드

| 용도                      | 도구    | 예시                                   |
| ------------------------- | ------- | -------------------------------------- |
| 등록·수정·삭제, 상태 변경 | JPA     | 주문 생성, 결제 승인, 상태 전이        |
| 단건·단순 조회            | JPA     | 회원, 메뉴 상세                        |
| 복잡한 조회               | MyBatis | 사장님 주문 목록, 검색 필터, 매출 통계 |

규칙

- **쓰기는 JPA로 통일**한다. MyBatis는 조회 전용.
- 두 도구는 같은 DataSource와 트랜잭션 매니저(`JpaTransactionManager`)를 사용한다.
- 같은 트랜잭션에서 JPA로 바꾼 뒤 MyBatis로 조회하면, 먼저 `flush()`를 호출한다.
- 패키지는 **도메인 먼저, 그 안에 계층** 순서로 나눈다.
- 호출 흐름: `Controller → Service(인터페이스) → ServiceImpl → Repository(JPA, 쓰기·단건 조회) / Mapper(MyBatis, 복잡한 조회)`
- ServiceImpl이 Repository와 Mapper를 모두 호출한다. Mapper에는 SELECT만 둔다.

```
com.delivery
├── order
│   ├── controller   # OrderApiController
│   ├── service      # OrderService (인터페이스)
│   │   └── impl     # OrderServiceImpl (@Transactional)
│   ├── repository   # OrderRepository (JPA)
│   ├── mapper       # OrderMapper (MyBatis, 조회 전용)
│   ├── entity       # OrderEntity, OrderItemEntity (@Entity)
│   └── vo           # 요청·응답·조회 결과 객체
├── payment          # order와 같은 구조
├── store
└── member

resources/mapper/{도메인}/{도메인}Mapper.xml   # 예: mapper/order/OrderMapper.xml
```

## 5. 테이블 초안

| 테이블         | 주요 컬럼                                                                                                 |
| -------------- | --------------------------------------------------------------------------------------------------------- |
| member         | id, email_enc(null 허용), email_hash(unique, null 허용), password(사장님·운영자만, BCrypt), nickname, role(CUSTOMER/OWNER/ADMIN)             |
| social_account | id, member_id, provider(KAKAO/NAVER/GOOGLE), provider_user_id — (provider, provider_user_id) unique       |
| refresh_token  | id, member_id, token_hash(unique), expires_at, is_revoked                                                 |
| store          | id, owner_id, name, min_order_amount, delivery_fee, is_open, image_file_group_id, use_yn                                                  |
| store_category | store_id + category_code(PK) — 가게당 1~3개 (ADR 0024) |
| menu           | id, store_id, name, price, is_sold_out, image_file_group_id, use_yn                                                      |
| customer_order | id, order_no(unique), member_id, store_id, menu_amount, delivery_fee, total_amount, status, cancel_reason_code, cancel_reason_detail, canceled_by(CUSTOMER/OWNER/SYSTEM), canceled_at, receiver_phone_enc, delivery_address_enc, delivery_address_detail_enc, request_memo |
| order_item     | id, order_id, menu_id, menu_name, unit_price, quantity                                                    |
| payment        | id, order_id, payment_key(unique), amount, status, approved_at                                            |
| code_group     | group_code(PK), group_name, use_yn                                                                        |
| code           | group_code + code(PK), code_name, sort_order, use_yn                                                      |
| attach_file_group | id, created_at |
| attach_file    | id, file_group_id, original_name_enc, stored_name(UUID), file_path, content_type, file_size, sort_order, use_yn |

`order_item`에는 주문 시점의 메뉴명과 가격을, `customer_order`에는 주문 시점의 배달팁을 복사해 둔다. 메뉴 가격이나 배달팁이 바뀌어도 과거 주문은 유지된다. `total_amount = menu_amount + delivery_fee`이며, 최소 주문 금액은 `menu_amount` 기준으로 검사한다.

`_enc` 컬럼은 앱에서 AES-256-GCM으로 암호화한 값, `_hash` 컬럼은 검색용 HMAC-SHA256 해시다 (ADR 0010). 배송지·연락처도 주문 시점 값을 복사해 암호화 저장한다.

### 코드값 관리 (ADR 0005)

| 종류               | 관리 위치                | 예                              |
| ------------------ | ------------------------ | ------------------------------- |
| 로직이 걸린 상태값 | Java enum                | 주문 상태, 결제 상태, 회원 역할 |
| 표시만 하는 코드값 | DB `code_group` / `code` | 아래 초기 그룹                  |

- 두 종류 모두 `GET /api/codes/{그룹}` 하나로 화면에 내려준다. 프론트는 출처를 구분하지 않는다.
- 초기 코드 그룹:

    | group_code       | 뜻                        | 쓰는 곳                             |
    | ---------------- | ------------------------- | ----------------------------------- |
    | `CANCEL_REASON`  | 손님 취소 사유            | `customer_order.cancel_reason_code` |
    | `REJECT_REASON`  | 가게 거절 사유            | `customer_order.cancel_reason_code` |
    | `STORE_CATEGORY` | 가게 분류 (한식, 치킨 등) | `store_category.category_code`             |

- 초기 코드 값 (`sort_order` 순):

    | group_code       | code             | code_name          |
    | ---------------- | ---------------- | ------------------ |
    | `CANCEL_REASON`  | `CHANGE_MIND`    | 단순 변심          |
    | `CANCEL_REASON`  | `WRONG_ORDER`    | 주문 내용 실수     |
    | `CANCEL_REASON`  | `WAIT_TOO_LONG`  | 수락 대기가 길어서 |
    | `CANCEL_REASON`  | `CHANGE_PAYMENT` | 결제 수단 변경     |
    | `CANCEL_REASON`  | `ETC`            | 기타               |
    | `REJECT_REASON`  | `OUT_OF_STOCK`   | 재료 소진          |
    | `REJECT_REASON`  | `TOO_BUSY`       | 주문 폭주          |
    | `REJECT_REASON`  | `CLOSING`        | 영업 마감          |
    | `REJECT_REASON`  | `OUT_OF_AREA`    | 배달 불가 지역     |
    | `REJECT_REASON`  | `ETC`            | 기타               |
    | `STORE_CATEGORY` | `KOREAN`         | 한식               |
    | `STORE_CATEGORY` | `CHICKEN`        | 치킨               |
    | `STORE_CATEGORY` | `PIZZA`          | 피자               |
    | `STORE_CATEGORY` | `CHINESE`        | 중식               |
    | `STORE_CATEGORY` | `JAPANESE`       | 일식·돈가스        |
    | `STORE_CATEGORY` | `SNACK`          | 분식               |
    | `STORE_CATEGORY` | `FAST_FOOD`      | 패스트푸드         |
    | `STORE_CATEGORY` | `CAFE`           | 카페·디저트        |

- `ETC`(기타)를 고르면 `cancel_reason_detail`에 직접 입력한 사유를 저장한다.
- 관리자 메뉴는 지금은 프론트 상수 파일 한 곳에서 관리하고, 필요하면 2차에 DB화한다.

## 6. 주문 상태

```
PAYMENT_PENDING → PAID → COOKING(수락) → COMPLETED
       │            │
       ▼            ▼
    FAILED       CANCELED (거절·취소 시 환불)
```

## 7. 결제 흐름

1. Next.js가 주문 생성을 요청한다.
2. Spring Boot가 금액을 계산해 `PAYMENT_PENDING` 주문을 저장한다.
3. Next.js에서 토스 결제창을 띄운다.
4. 인증에 성공하면 `successUrl`로 돌아온다. **아직 결제 완료가 아니다.**
5. Spring Boot가 저장된 주문 금액과 비교한 뒤 결제 승인 API를 호출한다.
6. 결제 정보를 저장하고 주문을 `PAID`로 바꾼다.

## 8. 반드시 처리할 것

- [ ] 금액 검증: 브라우저가 보낸 금액을 믿지 않기
- [ ] 중복 결제 방지: 멱등 키, unique 제약, 상태 확인
- [ ] 승인 성공 후 DB 저장 실패: 결제 취소 또는 재확인 작업
- [ ] 외부 API 호출을 긴 DB 트랜잭션 안에 넣지 않기
- [ ] 웹훅: 받은 내용을 결제 조회로 다시 확인, 중복 수신 대비
- [ ] 가게 거절 시 자동 환불
- [ ] 동시 요청 테스트 (취소와 수락이 겹치는 경우 등)

## 9. 진행 순서

1. 테이블 설계 (역할 3종 포함)
2. 결제 없이 주문 흐름 완성 (손님·사장님 화면, 역할별 API 권한 검사)
3. 테스트 결제 연동
4. 취소·웹훅·실패 처리
5. 운영자 화면 (주문·결제 조회, 환불 실패 재시도)
6. 동시 주문 테스트와 배포 — Docker Compose + Nginx upstream으로 **WAS 2대 로드 밸런싱**
7. (선택) 쿠버네티스(k3s) 전환 — 같은 이미지로 Deployment·Ingress 구성, 컨테이너 강제 종료 시 자동 복구 확인

### 디자인 일정 (개발과 병행)

| 시점                       | 디자인 작업                                                                                  |
| -------------------------- | -------------------------------------------------------------------------------------------- |
| 1단계(테이블 설계)와 동시  | 화면 목록 확정 → Claude Design으로 **손님·사장님** 시안 (실패·대기 같은 상태 화면 포함)      |
| 2단계 프론트 코딩 **직전** | 시안에서 디자인 토큰(색·글꼴·간격) 추출 → Tailwind 설정과 공용 컴포넌트로 디자인 시스템 구성 |
| 2~4단계                    | 화면 구현, 화면이 모이면 디자인 스킬(Impeccable / Hallmark)로 다듬기                         |
| 5단계 직전                 | 운영자 화면 시안 (같은 디자인 시스템 사용)                                                   |

## 참고

실제 돈을 받으려면 사업자등록과 결제사 계약이 필요하다. 가게 대신 돈을 받아 정산하는 구조는 법적 검토가 필요하다.
