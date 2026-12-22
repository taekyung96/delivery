# 대표 메뉴 스위치 · 배지 — 구현 지시서

사용자가 2026-12-22에 시안을 승인하고 구현을 요청했다. 브랜치: `feat/menu-category`(이어서 작업).
시안: `.playwright-mcp/mock-signature/`의 `OwnerMenuSignature`(1024), `OwnerMobileMenuSignature`·`OwnerMobileMenuEditSignature`·`OwnerMobileMenuSignatureLimit`(390). `.html`과 `.png`가 있다. 고치지 않는다. 로고·"영업 중"이 검게 보이는 것은 캡처용 사본 문제라 무시한다.

## 규칙

| # | 규칙 |
| - | ---- |
| S1 | 대표는 카테고리가 아니라 메뉴마다 켜고 끄는 표시다. 메뉴를 중복으로 만들지 않는다 |
| S2 | 가게당 최대 10개. 삭제된 메뉴는 세지 않고, 품절 메뉴는 센다 |
| S3 | 메뉴 수정에서 켜고 끄며 판매 스위치처럼 즉시 저장한다. 새 메뉴는 저장한 뒤 켤 수 있다(추가 화면에서는 판매 스위치와 똑같이 잠근다) |
| S4 | 품절·카테고리 이동·순서 변경은 대표 여부에 영향을 주지 않는다 |
| S5 | 사장님 목록에는 원래 카테고리에 한 번만 나오고 이름 옆에 "대표" 배지가 붙는다 |
| S6 | 손님 화면 표시는 이번 범위가 아니다 |

## DB — `V17__menu_signature.sql`

- `tb_menu.signature_yn char(1) NOT NULL DEFAULT 'N'` + CHECK(`Y`/`N`) + `COMMENT ON`. 이름은 `.claude/rules/db.md` 규칙.
- V1~V16은 고치지 않는다. 통합 테스트를 처음 돌리면 로컬 DB에 적용되므로 그 전에 내용을 확정한다. `SchemaMigrationTest`를 맞춘다.

## 백엔드

- `PATCH /api/owner/menus/{menuId}/signature` `{ signature: boolean }` → `MenuItem`. 모양은 `/sold-out`과 같게.
- `MenuItemResponseVo`에 `signature`를 추가한다. 추가·수정 요청 Vo에는 넣지 않는다.
- 켤 때 이미 10개면 409 `MENU_SIGNATURE_LIMIT`("대표 메뉴는 10개까지 고를 수 있어요"). 이미 켜진 메뉴를 다시 켜는 요청은 성공. 동시에 두 메뉴를 켜도 10개를 넘지 않게 `menuRepository.lockAllByStoreId`로 잠근 뒤 센다(잠그기 전에 같은 엔티티를 읽어 두면 옛값이 남으므로 잠근 결과에서 찾는다).
- 통합 테스트: 켜기·끄기·목록 반영, 11번째 409, 삭제하면 자리가 남, 켜진 메뉴 다시 켜기, 동시에 두 개 켜기(9개에서 최종 10개), 남의 메뉴 404, 손님 403, 메뉴 수정·품절·순서 저장 뒤에도 유지.

## 프론트

- `MenuEditForm`의 판매 스위치 아래에 "대표 메뉴" 줄. 문구는 시안 그대로: 평소 `손님 화면 맨 위에 모아 보여요 · 3/10`, 꺼진 메뉴인데 이미 10개면 스위치를 잠그고 빨간 글씨 `10개까지 고를 수 있어요. 다른 메뉴를 먼저 꺼 주세요`. 개수는 부모가 메뉴 목록에서 세어 넘긴다(태블릿·PC 패널, 모바일 수정 화면 모두).
- 판매 스위치와 같은 옵티미스틱 처리(`useOptimisticToggle`). 두 스위치의 처리 코드가 겹치면 하나로 묶는다. 누르는 즉시 폼의 스위치·개수와 왼쪽 목록의 배지가 함께 바뀌고, 실패하면 되돌아오며 서버 문구를 토스트로 보인다.
- **두 스위치를 빠르게 이어 눌러도 늦게 온 응답이 다른 스위치 값을 옛값으로 덮지 않게** 응답에서 바꾼 값만 반영한다(`MenuPageView.handleSoldOutChange`가 이미 그렇게 한다).
- 배지는 기존 `components/common/Badge`를 먼저 보고 맞는 변형이 있으면 쓴다. 긴 메뉴 이름은 말줄임하고 배지는 잘리지 않게 한다.
- 스위치에 설명 문구를 `aria-describedby`로 잇는다(공용 `Switch`가 지원하지 않으면 최소로 추가).
- 저장 안 한 입력(`useUnsavedGuard`)에는 넣지 않는다(즉시 저장이라서). 스위치를 바꿔도 입력 중인 다른 값은 유지한다.
- 디자인 토큰만 쓰고 임의값은 쓰지 않는다.

## 문서

- ADR 0028 `docs/adr/0028-signature-menu.md`: 카테고리로 두지 않고 메뉴의 표시로 둔 이유(중복 등록·이중 가격 관리 방지), 10개 제한. 0027은 고치지 않는다.
- `docs/api/store.md`, `docs/db/schema.md`, `docs/design/screens.md` 갱신.

## 지킬 것

- **8080·3000은 사용자가 테스트 중이다. 끄거나 다시 켜지 않는다.** 백엔드 빌드는 실행 중인 서버의 클래스를 덮지 않게 출력 폴더를 저장소 밖 임시 폴더로 돌린다(`-I` 초기화 스크립트로 `layout.buildDirectory` 지정, 지난번과 같은 방법).
- 화면 확인은 별도 빌드를 3100 포트에서 하고, `node node_modules/next/dist/bin/next start -p 3100`으로 띄운다. 끝나면 3100이 실제로 비었는지 확인한다(npx로 띄우면 자식 프로세스가 남는다).
- `.env*`는 읽지도 쓰지도 않고 우회하지 않는다. `./gradlew clean`, push, 커밋, `rm -rf`, `sudo` 금지. `.mcp.json`은 건드리지 않는다. 사용자의 가게·메뉴 데이터를 직접 바꾸지 않는다.
- 캡처·스크립트는 `.playwright-mcp/`에만 둔다.
- 지시서에 없는 결정은 가장 단순한 쪽으로 하고 보고에 적는다.

## 끝내기 전 확인

1. 백엔드 `build`, `integrationTest` 전체
2. `npx tsc --noEmit`, `npm run lint`, `npm run build`
3. Playwright(가짜 API) 1024·390: 시안과 나란히 비교, 켜기·끄기, 실패 되돌리기, 10개 잠금, 두 스위치 이어 누르기(응답 순서를 뒤집어), 긴 이름, 입력 중인 값 유지, 가로 넘침·콘솔 오류 없음. 기존 `.playwright-mcp/menucat-verify2.js`도 다시 돌린다(가짜 메뉴에 `signature` 추가).
4. 보고(한국어): 바뀐 파일, 명령과 실제 결과, 시안과 다른 점, 시안 없이 만든 것, 확인하지 못한 것.
