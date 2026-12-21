# 사장님 가게 관리 계획 — 가게 정보·영업 상태·대표 사진 업로드

**대상:** 사장님 `/owner/store`. 기획서 §9의 2단계(결제 없이 주문 흐름)의 첫 작업이다. 메뉴 관리, 손님 화면, 주문 보드가 모두 가게에 의존한다.
**기준 ADR:** 0005(코드값), 0007(다중 WAS), 0008(첨부파일), 0010(원본 파일명 암호화), 0019(명명 규칙)
**확인한 시안 파일:** `OwnerStore.dc.html`(태블릿 1024), `OwnerMobileStore.dc.html`(모바일 390). PC 1280은 캔버스 규칙 메모(사이드바 240·280px)를 따른다.

## 0. 시안 내용

| 영역           | 내용                                                                                                                               |
| -------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| 위쪽           | 제목 "가게 관리" + **저장** 버튼(primary). 모바일은 위쪽 바 ≡ + 제목                                                               |
| 영업 상태 카드 | "영업 중"(초록 점 + 글자) + 스위치(`role="switch"`). 설명 "끄면 손님 화면에 '준비 중'으로 보이고 새 주문을 받지 않아요"            |
| 기본 정보 카드 | 가게 이름 입력, 가게 분류 선택 상자(`<select>`, 코드 그룹 `STORE_CATEGORY` 8개 — 태블릿·모바일 시안 모두 select), 대표 사진(미리보기 + "jpg · png · webp, 5MB 이하" + **사진 바꾸기**) |
| 주문 조건 카드 | 최소 주문 금액(원), 배달팁(원) — 숫자 입력, 천 단위 쉼표                                                                           |

## 1. 설계 판단 (권장안 — 사용자 확인 필요)

| #   | 질문                      | 권장                                                                                                                                                                                               | 이유                                                                                                                                                                             |
| --- | ------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D1  | 가게는 누가 만드나        | **사장님이 처음 저장할 때 생성**한다. 가게가 없으면 같은 화면을 빈 값으로 보여 주고, 저장하면 생성한다. 그 전에는 영업 스위치와 사진을 비활성으로 두고 "가게 정보를 먼저 저장해 주세요"를 안내한다 | 기획서 범위에서 "가게 승인"은 제외됐다. 운영자 화면은 5단계라 지금은 운영자가 만들어 줄 방법이 없다                                                                              |
| D2  | 사장님 1명당 가게 수      | **1개**. V7에서 `tb_store.owner_user_id`에 UK를 추가하고, 기존 일반 인덱스는 지운다(UK가 대신함)                                                                                                   | 시안 전체(사이드바 "사장님 · 바삭치킨 역삼점")가 가게 1개 기준이다. 동시 저장 2번으로 가게 2개가 생기는 것도 DB가 막는다                                                         |
| D3  | 영업 상태는 언제 반영하나 | 스위치를 누르는 즉시 별도 API로 반영한다(`PATCH .../open`). 저장 버튼과 무관하다                                                                                                                   | 시안 설명대로 켜고 끄는 즉시 손님 화면에 영향이 가야 한다. 바쁜 시간에 저장 버튼까지 누를 필요가 없다                                                                            |
| D4  | 사진은 언제 올리나        | "사진 바꾸기"로 파일을 고르면 **즉시 업로드해 교체**한다(`PUT .../image`, multipart). 저장 버튼과 무관하다                                                                                         | 이름·금액 저장과 파일 전송을 한 요청에 섞지 않아 검증과 오류 처리가 단순하다. 메뉴 사진도 같은 방식으로 재사용한다                                                               |
| D5  | 사진 처리                 | 서버에서 파일 **내용**으로 형식(jpg·png·webp)을 확인하고 5MB 이하만 받는다. 긴 변 1280px 이하로 줄인 뒤 **JPEG(품질 0.85)로 다시 저장**한다                                                        | 다시 저장하면 EXIF(사진 속 촬영 위치 등)가 지워진다. JDK는 WebP를 읽지 못해 TwelveMonkeys `imageio-webp`(읽기 전용)를 추가한다. WebP 쓰기는 지원하지 않아 결과는 JPEG로 통일한다 |
| D6  | 사진 조회                 | `GET /api/files/{attachFileId}`, 비로그인 허용. `Cache-Control: public, max-age=31536000, immutable`                                                                                               | 파일명이 UUID라 내용이 바뀌지 않는다. 바꾸면 새 ID가 생긴다                                                                                                                      |
| D7  | 예전 사진                 | 교체하면 그룹 안의 기존 파일을 `use_yn = 'N'`으로 바꾼다. 실제 파일 삭제는 예약 작업(ShedLock 도입 때)으로 미룬다                                                                                  | backend.md 첨부파일 규칙                                                                                                                                                         |
| D8  | 가게 분류                 | 공용 코드 API `GET /api/codes/{groupCode}`(비로그인 허용)와 프론트 `useCodes`를 이번에 만든다                                                                                                      | ADR 0005: 라벨을 화면에 직접 쓰지 않는다. 손님 화면에서도 쓴다                                                                                                                   |
| D9  | 금액 범위                 | 최소 주문 금액 0 ~ 1,000,000원, 배달팁 0 ~ 100,000원, 정수                                                                                                                                         | 오타(0 하나 더)를 막는 상한. DB CHECK(≥ 0)는 이미 있다                                                                                                                           |
| D10 | 로컬 샘플                 | 샘플 사장님(`owner1@test.com`)에게는 가게를 미리 만들지 않는다                                                                                                                                     | 첫 저장 = 생성 흐름을 확인할 수 있게. 손님 화면 작업 때 샘플 가게 시드를 다시 검토한다                                                                                           |

- 컬럼 이름 `delivery_fee`(배달팁)는 `_amount` 규칙과 다르다. 하지만 `tb_order`도 같은 이름을 쓰므로 이번에는 바꾸지 않는다. Java 필드는 `deliveryFee`로 둔다.

## 2. DB — V7 마이그레이션

```sql
-- 사장님 1명당 가게 1개 (D2). UK 인덱스가 owner_user_id 조회도 맡으므로 기존 일반 인덱스는 지운다
ALTER TABLE tb_store ADD CONSTRAINT tb_store_owner_user_id_uk UNIQUE (owner_user_id);
DROP INDEX idx_tb_store_owner_user_id;
COMMENT ON COLUMN tb_store.owner_user_id IS '사장님 사용자 ID — 사장님 1명당 가게 1개 (UK)';
```

- `SchemaMigrationTest`가 인덱스·제약 목록을 비교한다면 그 테스트도 함께 고친다.

## 3. API

| 메서드·경로                     | 권한  | 요청                                                       | 응답 `data`                                          |
| ------------------------------- | ----- | ---------------------------------------------------------- | ---------------------------------------------------- |
| `GET /api/codes/{groupCode}`    | 모두  | —                                                          | `[{ code, codeName }]` (`use_yn='Y'`, 정렬 순서대로) |
| `GET /api/owner/store`          | OWNER | —                                                          | `StoreDetail` 또는 `null`(가게 없음)                 |
| `PUT /api/owner/store`          | OWNER | `{ storeName, categoryCode, minOrderAmount, deliveryFee }` | `StoreDetail` — 없으면 생성, 있으면 수정             |
| `PATCH /api/owner/store/open`   | OWNER | `{ open: boolean }`                                        | `StoreDetail`                                        |
| `PUT /api/owner/store/image`    | OWNER | multipart `file`                                           | `StoreDetail`                                        |
| `GET /api/files/{attachFileId}` | 모두  | —                                                          | 이미지 바이트 (`use_yn='N'`이거나 없으면 404)        |

- `StoreDetail` = `{ storeId, storeName, categoryCode, minOrderAmount, deliveryFee, open, imageUrl }`. `imageUrl`은 `/api/files/{id}` 또는 `null`.
- 가게는 로그인한 사장님의 `owner_user_id`로만 찾는다. 경로에 storeId를 받지 않으므로 남의 가게를 고칠 수 없다.
- 검증: 이름은 1~50자(앞뒤 공백 제거), 분류는 `STORE_CATEGORY`의 사용 중인 코드여야 한다(아니면 `INVALID_INPUT`), 금액은 D9 범위. 가게가 없는데 open·image를 호출하면 `STORE_NOT_FOUND`(404)를 준다.
- 사진 오류: 형식이 아니면 `INVALID_FILE_TYPE`(400), 5MB를 넘으면 `FILE_TOO_LARGE`(413)를 준다. Spring `spring.servlet.multipart.max-file-size`도 5MB로 맞추고, 그 예외도 `FILE_TOO_LARGE`로 변환한다.
- 업로드 순서: ① 검증·리사이즈(메모리) → ② 파일 저장 → ③ 트랜잭션(그룹이 없으면 생성, 기존 파일 `use_yn=N`, 새 행 추가, 가게에 그룹 연결). ③이 실패하면 ②에서 저장한 파일을 지운다(고아 파일 방지).

## 4. 백엔드 구조

| 위치     | 내용                                                                                                                                                                                                                                                                                                                                    |
| -------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `code/`  | `CodeApiController`, `CodeService`, MyBatis 또는 JPA 조회(기존 패턴 확인 후 선택)                                                                                                                                                                                                                                                       |
| `file/`  | `FileApiController`(`GET /api/files/{id}`), `FileService`(`replaceImage(groupId, purpose, MultipartFile)` → 그룹 ID), `FileStorage` 인터페이스 + `LocalFileStorage`(경로 `file.local-path`, 하위 폴더 `{purpose}/{yyyy}/{MM}/{uuid}.jpg`), `ImageProcessor`(형식 확인·리사이즈·JPEG 재저장), `AttachFileGroupEntity`·`AttachFileEntity` |
| `store/` | `StoreOwnerApiController`(`/api/owner/store`), `StoreService`, `StoreEntity`                                                                                                                                                                                                                                                            |
| `global` | `ErrorCode`에 `STORE_NOT_FOUND`·`INVALID_FILE_TYPE`·`FILE_TOO_LARGE` 추가, `SecurityConfig`에 `/api/codes/**`·`GET /api/files/**` permitAll, `/api/owner/**` OWNER                                                                                                                                                                      |
| yml      | `file.local-path` — local은 `./upload`(`.gitignore`에 추가), test는 임시 폴더. `spring.servlet.multipart` 5MB                                                                                                                                                                                                                           |

- 원본 파일명은 `CryptoUtils`로 암호화해 `original_name_enc`에 저장한다(ADR 0010). 파일 경로와 원본명은 로그에 남기지 않는다.

## 5. 프론트

| 위치                                                            | 내용                                                                                                                                                                           |
| --------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `lib/api/store.ts`, `lib/api/code.ts`                           | `fetchMyStore`, `saveMyStore`, `changeStoreOpen`, `uploadStoreImage`, `fetchCodes`. multipart를 지원하도록 `apiFetch` 확인(Content-Type 자동)                                  |
| `hooks/useCodes.ts`                                             | `useCodes('STORE_CATEGORY')`                                                                                                                                                   |
| `components/common/`                                            | `Switch`, `Chip`(디자인 시스템 컴포넌트), `PictureFrame`(비율 고정 + `object-fit: cover`, 없음·실패는 회색 칸), `AmountField`(천 단위 쉼표 숫자 입력 — 메뉴 가격에서도 재사용) |
| `app/owner/(main)/store/page.tsx` + `_components/StoreForm.tsx` | 시안 배치. 저장 중·성공(토스트 또는 상태 문구)·오류 상태                                                                                                                       |

- 스위치는 키보드(Space·Enter)로 조작할 수 있어야 하고 `role="switch"`와 `aria-checked`를 둔다. 사진 바꾸기는 `<label>` + 숨긴 `<input type="file" accept="image/jpeg,image/png,image/webp">`로 만든다.
- 영업 상태가 바뀌면 사이드바와 위쪽 바의 가게 표시도 갱신할지는 레이아웃 코드를 확인해 정한다(지금 사이드바 가게 이름이 고정값이면 `fetchMyStore`로 바꾼다).

## 6. 테스트

- 단위: `ImageProcessor` — 형식 판별(내용 기준, 확장자 속임 거부), 리사이즈 크기, EXIF 제거(재저장 결과에 메타데이터 없음). 금액·이름 검증
- 통합: 가게 없음 → `null`, 첫 PUT으로 생성, 두 번째 PUT으로 수정, 다른 사장님은 남의 가게를 볼 수 없음, open 전환, 사진 업로드 후 `GET /api/files/{id}` 200·이전 사진 404, 5MB 초과 413, 위조 파일 400, 손님·비로그인 403/401, 코드 API

## 7. 작업 순서 (브랜치 `feat/owner-store`)

| Task | 담당   | 내용                                                                       |
| ---- | ------ | -------------------------------------------------------------------------- |
| 0    | Opus   | 이 계획서 확정                                                             |
| 1    | Sonnet | V7 + 코드 API + 파일 도메인(저장·처리·조회) + 단위·통합 테스트             |
| 2    | Sonnet | 가게 API(`/api/owner/store`) + 통합 테스트                                 |
| 3    | Sonnet | 프론트: 공용 컴포넌트·`useCodes`·가게 관리 화면                            |
| 4    | Opus   | 시안 대조(390·1024·1280), 리뷰, 문서(`docs/api/store.md`, `schema.md`), PR |
