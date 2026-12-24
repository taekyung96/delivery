# 가게·메뉴·코드·첨부파일 API

> 기준: 계획서 `.notes/2026-12-21-owner-store.md`, ADR [0005](../adr/0005-code-management.md)(코드값), [0008](../adr/0008-file-storage.md)(첨부파일). 공통 응답 형태·CSRF·쿠키는 [auth.md](auth.md) §1을 따른다.

## 1. API 목록

| 메서드·경로 | 권한 | 요청 | 응답 `data` |
| --- | --- | --- | --- |
| `GET /api/codes/{groupCode}` | 모두 | — | `[{ code, codeName, use }]` — 사용 안 함 포함, 정렬 순서대로. 고르는 화면은 `use`로 거른다 |
| `GET /api/owner/store` | `OWNER` | — | `StoreDetail` 또는 `null`(아직 가게 없음) |
| `PUT /api/owner/store` | `OWNER` | `{ storeName, categoryCodes, minOrderAmount, deliveryFee }` | `StoreDetail` — 없으면 생성, 있으면 수정 |
| `PATCH /api/owner/store/open` | `OWNER` | `{ open }` | `StoreDetail` |
| `PUT /api/owner/store/image` | `OWNER` | multipart `file` | `StoreDetail` |
| `GET /api/files/{attachFileId}` | 모두 | — | 이미지 바이트 (`Cache-Control: public, max-age=31536000, immutable`) |

- `StoreDetail` = `{ storeId, storeName, categoryCodes, minOrderAmount, deliveryFee, open, imageUrl }`. `imageUrl`은 `/api/files/{id}` 또는 `null`. `categoryCodes`는 문자열 배열이고, 화면 표시 순서는 코드 목록 API 순서를 따른다.
- 가게는 로그인한 사장님 기준으로만 찾는다(경로에 storeId 없음). 사장님 1명당 가게 1개(`tb_store.owner_user_id` UK, V7).
- 영업 상태와 사진은 저장 버튼과 별개로 즉시 반영된다.

## 2. 검증

| 항목 | 규칙 | 실패 |
| --- | --- | --- |
| 가게 이름 | 앞뒤 공백 제거 후 1~50자 | `INVALID_INPUT` |
| 가게 분류 | 1~3개, `STORE_CATEGORY`의 코드 (ADR 0024). 새로 더하는 분류는 사용 중이어야 하고, 이미 가진 분류는 사용 안 함이어도 저장된다 | `INVALID_INPUT` |
| 최소 주문 금액 | 0 ~ 1,000,000원 | `INVALID_INPUT` |
| 배달팁 | 0 ~ 100,000원 | `INVALID_INPUT` |
| 가게 없이 영업 상태·사진 변경 | — | `STORE_NOT_FOUND` (404) |
| 사진 형식 | 파일 **내용**으로 jpg·png·webp 판별 (확장자·Content-Type 무시) | `INVALID_FILE_TYPE` (400) |
| 사진 크기 | 5MB 이하, 4,000만 화소 이하 | `FILE_TOO_LARGE` (413) |

## 3. 사진 처리

1. 형식·크기 확인 → 긴 변 1280px 이하로 줄이고(작으면 그대로) JPEG(품질 0.85)로 다시 저장한다. 이 과정에서 EXIF(촬영 위치 등)가 지워진다. 투명 배경(PNG)은 흰색으로 채운다.
2. 저장 위치 `file.local-path` 아래 `{용도}/{yyyy}/{MM}/{UUID}.jpg` (가게 사진 용도 `store`). 원본 파일명은 암호화해 DB에 둔다.
3. 교체하면 이전 파일은 `use_yn = 'N'`이 되어 바로 404가 된다. 실제 파일 삭제는 예약 작업 도입 때 만든다.
4. DB 저장이 실패하면 방금 쓴 파일을 지운다.

## 4. 메뉴 (사장님)

> 계획서 `.notes/2026-12-21-owner-menu.md`. 모두 `OWNER` 권한, 로그인한 사장님 가게의 메뉴만 다룬다.

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/owner/menus` | — | `[MenuItem]` — 삭제 제외, 화면 순서(카테고리 순 → 분류 없음 → 메뉴 순) |
| `POST /api/owner/menus` | `{ menuName, menuDescription, menuPrice, menuCategoryId, optionGroups }` + `Idempotency-Key` 헤더(ADR 0021) | `MenuItem` |
| `PUT /api/owner/menus/{menuId}` | 위와 같음 | `MenuItem` |
| `PATCH /api/owner/menus/{menuId}/sold-out` | `{ soldOut }` | `MenuItem` |
| `PATCH /api/owner/menus/options/{menuOptionId}/sold-out` | `{ soldOut }` | `{ menuOptionId, optionName, extraAmount, soldOut }` — 옵션 선택지 품절 |
| `PATCH /api/owner/menus/{menuId}/signature` | `{ signature }` | `MenuItem` — 대표 메뉴 표시 |
| `PUT /api/owner/menus/{menuId}/image` | multipart `file` (가게 사진과 같은 규칙) | `MenuItem` |
| `DELETE /api/owner/menus/{menuId}` | — | `null` — 숨김 처리(`use_yn = 'N'`), 주문 내역은 남는다 |
| `PUT /api/owner/menus/order` | `{ groups: [{ menuCategoryId \| null, menuIds }] }` 메뉴 전체 | `[MenuItem]` |
| `GET /api/owner/menu-categories` | — | `[{ menuCategoryId, menuCategoryName }]` — 화면 순서 |
| `POST /api/owner/menu-categories` | `{ menuCategoryName }` + `Idempotency-Key` | 만든 카테고리(맨 뒤) |
| `PUT /api/owner/menu-categories/{menuCategoryId}` | `{ menuCategoryName }` | 바뀐 카테고리 |
| `DELETE /api/owner/menu-categories/{menuCategoryId}` | — | `null` — 메뉴는 남고 "분류 없음"의 맨 뒤로 |
| `PUT /api/owner/menu-categories/order` | `{ menuCategoryIds }` 카테고리 전체 | 카테고리 목록 |

- `MenuItem` = `{ menuId, menuName, menuDescription, menuPrice, soldOut, signature, imageUrl, menuCategoryId, optionGroups }`. `menuCategoryId`는 선택이며 없으면 "분류 없음"이다.
- 옵션(ADR 0030): 응답 `optionGroups` = `[{ menuOptionGroupId, optionGroupName, required, maxSelectCount, options: [{ menuOptionId, optionName, extraAmount, soldOut }] }]`. 요청은 `soldOut`이 없고 ID가 없으면 새로 만든다. 배열 순서가 표시 순서다. `optionGroups`가 `null`이면 그대로 두고 `[]`이면 모두 지운다. 요청에 없는 그룹·선택지는 삭제한다.
- 옵션 검증: 메뉴당 그룹 10개, 그룹당 선택지 1~30개, 이름 1~30자(같은 묶음 안 중복 불가), 추가 금액 0~1,000,000원, 최대 선택 수 1~선택지 수(400 `INVALID_INPUT`). 이 메뉴에 없는 ID, 다른 그룹으로 옮긴 선택지, 중복 ID는 409 `MENU_LIST_CHANGED`. 저장은 품절 값을 바꾸지 않는다. 내 가게의 판매 메뉴가 아닌 선택지의 품절 변경은 404 `MENU_NOT_FOUND`.
- 대표 메뉴는 가게당 10개까지(삭제된 메뉴는 세지 않고 품절 메뉴는 센다). 10개일 때 새로 켜면 409 `MENU_SIGNATURE_LIMIT`, 이미 켜진 메뉴를 다시 켜는 요청은 성공한다(ADR 0028). 추가·수정 요청에는 `signature`가 없고, 품절·카테고리 이동·순서 저장은 대표 여부를 바꾸지 않는다.
- 새 메뉴와 카테고리를 바꾼 메뉴는 그 카테고리의 맨 뒤로 간다. 카테고리가 그대로면 순서도 그대로다.
- 카테고리 이름은 앞뒤 공백 제거 후 1~20자, 가게 안 중복 불가(409 `MENU_CATEGORY_DUPLICATED`), 가게당 20개까지(400). 남의·없는 카테고리는 404 `MENU_CATEGORY_NOT_FOUND`.
- 순서 저장은 전체 배치를 받는다. 지금 메뉴(카테고리) 집합과 다르면(누락·추가·중복·남의 것, 같은 묶음 두 번, 지워진 카테고리) 아무것도 바꾸지 않고 409 `MENU_LIST_CHANGED`. 메뉴가 없는 카테고리는 `groups`에서 빠져도 된다.
- 검증: 이름 1~50자, 설명 0~100자(비면 `null`), 가격 0 ~ 1,000,000원. 가게가 없으면 `STORE_NOT_FOUND`, 남의 메뉴·삭제된 메뉴는 `MENU_NOT_FOUND`(404 — 있는지 드러내지 않는다).
- 메뉴 추가는 멱등 키가 필수다. 같은 키로 다시 오면 처음 응답을 그대로 돌려주고 새로 만들지 않는다. 키가 없으면 `IDEMPOTENCY_KEY_REQUIRED`(400), 처리 중이면 `REQUEST_IN_PROGRESS`(409), 다른 API에 이미 쓴 키면 `IDEMPOTENCY_KEY_CONFLICT`(422).
