# 운영자 API — 사장님 관리

> 기준: 계획서 `.notes/2026-12-21-admin-owners.md`, ADR [0010](../adr/0010-encryption.md)(이메일 암호화·해시), [0020](../adr/0020-login-security.md)(설정 링크·계정 정지). 모두 `ADMIN` 권한이 필요하고, 다른 역할이 부르면 `FORBIDDEN`(403)이다. 공통 응답·CSRF는 [auth.md](auth.md) §1.

## 1. API 목록

| 메서드·경로                                            | 요청                  | 응답 `data`                                                                            |
| ------------------------------------------------------ | --------------------- | -------------------------------------------------------------------------------------- |
| `GET /api/admin/owners`                                | `?status=&q=&page=`   | `OwnerList`                                                                            |
| `GET /api/admin/owners/{userId}`                       | —                     | `OwnerDetail` (사장님이 아니거나 없으면 `NOT_FOUND`)                                   |
| `POST /api/admin/owners`                               | `{ email, userName }` | `{ userId, userName, mailSent, setupUrl? }` — 설정 링크 메일 발송 ([auth.md](auth.md)) |
| `POST /api/admin/owners/{userId}/password-setup-link`  | —                     | 위와 같음 — 이전 링크는 무효                                                           |
| `POST /api/admin/users/{userId}/suspend` · `/activate` | —                     | `null`                                                                                 |

## 2. 목록 `GET /api/admin/owners`

| 파라미터 | 뜻                                                                                                     |
| -------- | ------------------------------------------------------------------------------------------------------ |
| `status` | `ACTIVE`(사용 중) · `PENDING`(비밀번호 설정 전) · `SUSPENDED`(정지) · 없음(전체)                       |
| `q`      | `@`가 있으면 **이메일 정확히 일치**(해시 비교 — 암호화 저장이라 부분 검색 불가), 없으면 이름 부분 일치 |
| `page`   | 0부터. 한 페이지 20명, 최근 등록순                                                                     |

```json
{
    "items": [
        {
            "userId": 10,
            "userName": "김민준",
            "maskedEmail": "m****@naver.com",
            "storeName": "바삭치킨 역삼점",
            "ownerStatus": "ACTIVE",
            "lastLoginAt": "2026-12-21T09:42:00+09:00",
            "createdAt": "2026-12-02T10:00:00+09:00"
        }
    ],
    "page": 0,
    "totalPages": 1,
    "totalCount": 6,
    "counts": { "all": 6, "active": 3, "pending": 2, "suspended": 1 }
}
```

- `ownerStatus`는 서버가 계산한다: 정지면 `SUSPENDED`, 아니고 비밀번호가 없으면 `PENDING`, 그 외 `ACTIVE`.
- `counts`는 검색어(`q`)만 반영하고 상태 필터는 무시한다(필터 칩 건수용).
- 이메일은 목록에서 가려서만 준다(앞 1글자 + `****` + `@도메인`). `storeName`은 가게가 없으면 `null`.
- 조회는 MyBatis `UserAdminMapper.xml`(사장님 + 가게 LEFT JOIN).

## 3. 상세 `GET /api/admin/owners/{userId}`

```json
{
    "userId": 10,
    "userName": "김민준",
    "userEmail": "minjun.kim@naver.com",
    "ownerStatus": "ACTIVE",
    "createdAt": "…",
    "passwordChangedAt": "…",
    "lastLoginAt": "…",
    "store": {
        "storeName": "바삭치킨 역삼점",
        "categoryCodes": ["CHICKEN"],
        "open": true,
        "minOrderAmount": 15000,
        "deliveryFee": 3000
    },
    "recentLogins": [
        {
            "loginAt": "…",
            "success": false,
            "failureReason": "BAD_CREDENTIALS",
            "maskedIp": "211.36.**.**"
        }
    ]
}
```

- 원문 이메일은 상세에서만 준다. `store`는 가게가 없으면 `null`.
- `recentLogins`는 최근 10건, 최신순. IP는 IPv4 앞 2칸, IPv6 앞 4그룹만 보여 준다.
- `failureReason` 값은 [auth.md](auth.md)와 `tb_user_login_history.failure_reason` 코멘트를 따른다. 화면 라벨은 `lib/utils/loginFailureLabel.ts`.

# 운영자 API — 메일 관리

> 기준: ADR [0025](../adr/0025-mail-template-editor.md). `ADMIN` 전용, 경로 앞부분은 `/api/admin/mail`.

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /templates` | — | `[{ templateCode, templateName, subject, updatedAt }]` |
| `GET /templates/{code}` | — | 위 + `bodyHtml, version, variables: [{ key, label, sample, subjectAllowed, required }]` |
| `PUT /templates/{code}` | `{ subject, bodyHtml, version }` | 상세와 같음. 버전이 다르면 409 `MAIL_TEMPLATE_CHANGED` |
| `POST /templates/{code}/preview` | `{ subject, bodyHtml, values? }` | `{ fromName, subject, html, summary }` |
| `POST /templates/{code}/test-send` | 위와 같음, `Idempotency-Key` 필수 | `{ sent }` |
| `GET /histories` | `?result=SUCCESS\|FAIL&q=&days=7\|30\|90&page=` | `{ items, page, totalPages, totalCount, counts: { all, success, fail } }` |

- 저장·테스트 발송 검사(정화한 결과 기준): 제목 1~200자·줄바꿈 없음, 본문 글자 있음, `{setupUrl}` 버튼 있음,
  목록에 없는 `{영문자}` 거부(제목은 `subjectAllowed`만). 어긋나면 `INVALID_INPUT`과 항목을 알려 주는 문구.
- `values`는 `setupUrl`을 뺀 치환문자만 쓴다(한 줄, 100자 이하). 없으면 예시 값. `setupUrl`은 항상 동작하지 않는 예시 주소다.
- `histories`의 `items`: `{ historyId, sentAt, templateName, userName, maskedEmail, success, failureReason, test }`.
  `days`가 없으면 전체 기간, 한 페이지 20건. `q`에 `@`가 있으면 이메일 정확 일치, 없으면 이름 부분 일치. `counts`는 `q`·`days`만 반영한다.

## 메일 캠페인과 캠페인용 템플릿 (ADR [0026](../adr/0026-mail-campaign.md))

경로 앞부분은 `/api/admin/mail`.

| 메서드·경로 | 요청 | 응답·비고 |
| --- | --- | --- |
| `POST /templates` | `{ templateName, subject, bodyHtml, variables[] }` | 캠페인용 템플릿 생성. 멱등 키 |
| `PUT /templates/{code}` | 기존 항목 + 캠페인용은 `templateName`, `variables` | 자동 발송용에 두 항목을 보내면 400 |
| `DELETE /templates/{code}` | — | 캠페인용만. 목록에서 숨김 |
| `POST /templates/preview`, `/templates/test-send` | `{ subject, bodyHtml, values, variables }` | 저장 전 새 템플릿 |
| `GET /templates/{code}/recipient-form` | — | 명단 양식 xlsx |
| `GET /campaigns` | `status`, `q`, `page` | 한 페이지 20건, 상태별 `counts` |
| `POST /campaigns` | `{ campaignName, templateCode }` | 작성 중 캠페인. 멱등 키 |
| `GET` · `PUT /campaigns/{id}` | 이름·템플릿·제목·본문·받는 사람·공통 값·`version` | 작성 중만 수정. 템플릿을 바꾸면 내용을 다시 복사하고 명단을 비움 |
| `POST /campaigns/{id}/preview` | `{ subject?, bodyHtml?, commonValues? }` | 첫 번째 받는 사람 값, 없으면 예시 값 |
| `POST /campaigns/{id}/recipients` | multipart `file` (xlsx·CSV, 2MB, 1,000명) | 명단 전체 교체 |
| `GET /campaigns/{id}/recipients` | `status`, `q`, `page` | 제외·실패가 먼저. 이메일은 가림(형식이 틀린 주소는 그대로) |
| `GET /campaigns/{id}/recipients/excluded-file` | — | 제외된 줄 xlsx |
| `POST /campaigns/{id}/send` | `{ version, recipientCount }` | 다르면 409 `MAIL_CAMPAIGN_CHANGED`, 한도 초과 409 `MAIL_DAILY_LIMIT`. 멱등 키 |
| `POST /campaigns/{id}/resend-failed` | — | 결과가 확인된 실패만. 멱등 키 |
| `DELETE /campaigns/{id}` | — | 보내는 중이면 409 `MAIL_CAMPAIGN_STATE`. 발송 이력은 남김 |

- `histories`의 `items`에 `campaignName`이 더해진다. 저장 전 새 템플릿의 테스트 발송은 `templateName`이 "저장 전 템플릿"이다.
