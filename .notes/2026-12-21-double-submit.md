# 이중 저장 방지 계획 — 공용 로딩·중복 실행 차단 + 서버 멱등 키 (ADR 0021)

**배경:** 사용자 요청(2026-12-21) — 운영자 등록 대화상자에서 처리 중 취소가 눌림, 스피너·로딩 공용화, 등록·수정·삭제 전부 적용, 서버 이중 저장 방지.
**브랜치:** `feat/owner-menu`에 이어서 (V8이 이미 로컬 DB에 적용돼 멱등 키 테이블은 V9 — 메뉴와 한 PR).

## Task A — 서버 멱등 키 (Opus, 사용자 승인 2026-12-21)

| 위치                  | 내용                                                                                                                                                                                                                                                                                                                            |
| --------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| V9                    | `tb_idempotency_key`: `idempotency_key_id` PK, `user_id` FK, `idempotency_key` varchar(64), `request_method` varchar(10), `request_path` varchar(200), `request_hash` varchar(64), `response_status` int NULL, `response_body` text NULL, `completed_yn` char(1), `created_at`, `updated_at`. UK (`user_id`, `idempotency_key`) |
| `global/idempotency/` | `@Idempotent` 표시, `IdempotencyInterceptor`(preHandle: 키 확인·선점·재생, afterCompletion: 실패면 삭제), `IdempotencyResponseAdvice`(성공 본문 저장), `IdempotencyKeyService`(REQUIRES_NEW 트랜잭션)                                                                                                                           |
| `ErrorCode`           | `IDEMPOTENCY_KEY_REQUIRED`(400), `REQUEST_IN_PROGRESS`(409), `IDEMPOTENCY_KEY_REUSED`(422)                                                                                                                                                                                                                                      |
| 적용                  | `POST /api/owner/menus`, `POST /api/admin/owners`                                                                                                                                                                                                                                                                               |
| 프론트 `apiFetch`     | POST 한 번 호출당 `crypto.randomUUID()` 키 하나 — 자체 재전송에도 같은 키                                                                                                                                                                                                                                                       |
| 테스트                | 같은 키 두 번 → 메뉴 1건 + 같은 응답, 키 없음 400, 다른 본문 422, 실패 후 같은 키 재시도 가능, 다른 사용자 같은 키는 별개                                                                                                                                                                                                       |

- 본문 해시: 요청 본문(SHA-256). multipart는 대상 아님.

## Task B — 화면 공용 로딩·중복 실행 차단 (Sonnet)

| 위치                            | 내용                                                                                                                                                                                           |
| ------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `components/common/Spinner.tsx` | 크기 2종, `role="status"` + 숨은 "처리 중" 글자, `prefers-reduced-motion`이면 회전 대신 깜빡임 없이 정지 표시                                                                                  |
| `Button`                        | `loading` 속성: 스피너 + `disabled` + `aria-busy`. 글자는 그대로 두고 스피너를 앞에                                                                                                            |
| `hooks/useAsyncAction.ts`       | `{ run, pending }` — ref 가드로 실행 중 재호출 무시, 언마운트 뒤 상태 갱신 안 함, 오류는 호출부로 던짐                                                                                         |
| 적용                            | 데이터를 바꾸는 **모든** 요청: 로그인·로그아웃, 비밀번호 변경·설정, 가게 저장·영업 전환·사진, 운영자 등록·재발송·정지·해제, 메뉴 전부(Task C). 화면별 `submitting` 상태는 `pending`으로 바꾼다 |
| 화면 불러오는 중                | 기존 "불러오는 중" 문구 자리에 `Spinner`                                                                                                                                                       |

## Task C — 메뉴 화면 (Sonnet, `.notes/2026-12-21-owner-menu.md` Task 2) — Task B의 공용 장치 위에서
