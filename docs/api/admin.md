# 운영자 API — 사장님 관리

> 기준: 계획서 `.notes/2026-12-21-admin-owners.md`, ADR [0010](../adr/0010-encryption.md)(이메일 암호화·해시), [0020](../adr/0020-login-security.md)(설정 링크·계정 정지). 모두 `ADMIN` 권한이 필요하고, 다른 역할이 부르면 `FORBIDDEN`(403)이고, 운영자라도 그 메뉴 권한이 없으면 `MENU_FORBIDDEN`(403)이다(맨 아래 "운영자 권한과 메뉴"). 공통 응답·CSRF는 [auth.md](auth.md) §1.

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
| `GET /histories` | `?result=SUCCESS\|FAIL&q=&from=&to=&page=` | `{ items, page, totalPages, totalCount, counts: { all, success, fail } }` |

- 저장·테스트 발송 검사(정화한 결과 기준): 제목 1~200자·줄바꿈 없음, 본문 글자 있음, `{setupUrl}` 버튼 있음,
  목록에 없는 `{영문자}` 거부(제목은 `subjectAllowed`만). 어긋나면 `INVALID_INPUT`과 항목을 알려 주는 문구.
- `values`는 `setupUrl`을 뺀 치환문자만 쓴다(한 줄, 100자 이하). 없으면 예시 값. `setupUrl`은 항상 동작하지 않는 예시 주소다.
- `histories`의 `items`: `{ historyId, sentAt, templateName, userName, maskedEmail, success, failureReason, test }`.
  `from`·`to`(목록 공통 규칙과 같다)가 없으면 전체 기간, 한 페이지 20건. `q`에 `@`가 있으면 이메일 정확 일치, 없으면 이름 부분 일치. `counts`는 `q`·기간만 반영한다.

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
| `GET /campaigns/{id}/recipients/excluded-file` | — | 제외된 줄 xlsx. 받을 때마다 작업 기록을 남긴다 |
| `POST /campaigns/{id}/send` | `{ version, recipientCount }` | 다르면 409 `MAIL_CAMPAIGN_CHANGED`, 한도 초과 409 `MAIL_DAILY_LIMIT`. 멱등 키 |
| `POST /campaigns/{id}/resend-failed` | — | 결과가 확인된 실패만. 멱등 키 |
| `DELETE /campaigns/{id}` | — | 보내는 중이면 409 `MAIL_CAMPAIGN_STATE`. 발송 이력은 남김 |

- `histories`의 `items`에 `campaignName`이 더해진다. 저장 전 새 템플릿의 테스트 발송은 `templateName`이 "저장 전 템플릿"이다.

---

# 운영자 조회 — 로그인 이력·주문·가게

> 기준: 지시서 `.notes/2026-12-22-admin-rest.md`. 모두 `ADMIN` 전용 조회 API이며 상태를 바꾸지 않는다.

목록 공통: `page`(0부터, 한 쪽 20건), `q`(검색어), `from`·`to`(`YYYY-MM-DD`, 한국 날짜, 양 끝 포함, 둘 다 없으면 전체. 하나만 있거나 순서가 바뀌었거나 366일을 넘으면 400). 응답은 `{ items, page, totalPages, totalCount, counts }`이고, `counts`(상태 칩의 건수)는 검색·기간만 적용하고 상태 필터는 적용하지 않는다.

| 메서드·경로 | 요청 | 항목·응답 |
| --- | --- | --- |
| `GET /api/admin/logins` | `?result=SUCCESS\|FAIL&q=&from=&to=&page=` | `historyId, loginAt, userName, maskedEmail, userRole, loginType, success, failureReason, maskedIp`. `counts`는 `all, success, fail` |
| `GET /api/admin/orders` | `?status=PAID\|COOKING\|COMPLETED\|CLOSED\|REFUND_FAILED&q=&from=&to=&page=` | `orderId, orderNo, storeName, itemSummary, totalAmount, status, statusLabel, testOrder, orderedAt, refundFailed`. `counts`는 `all, paid, cooking, completed, closed`(취소·실패)`, refundFailed`. `REFUND_FAILED` 목록과 `refundFailed` 건수는 기간을 반영하지 않는다. `q`는 주문번호·가게 이름 |
| `GET /api/admin/orders/file` | `?status=&q=&from=&to=` | 목록과 같은 조건의 모든 주문 xlsx(주문번호·가게·메뉴·금액·상태·구분·접수). 작업 기록에 남긴다(ADR 0048). 10,000건을 넘으면 400 |
| `GET /api/admin/orders/{orderId}` | — | 메뉴·금액, 손님 이름, 연락처·배송지(**진행 중인 주문도 항상 가림**), 요청사항, 결제 `paymentStatusLabel`·`paymentMethod`·`refundedAt`(결제가 없는 주문은 `null`), 환불에 실패해 다시 시도하는 중이면 `refundFailure{code, reason, attemptedAt, nextAttemptAt}`(아니면 `null`), 진행 기록 `progress[{type, title, detail, at}]` |
| `POST /api/admin/orders/{orderId}/refund/retry` | — | `{refunded}`. 환불을 바로 다시 요청하고 작업 기록에 남긴다(ADR 0041). 이미 환불됐으면 토스를 부르지 않고 `true`, 환불할 결제가 없으면 409 `REFUND_NOT_REQUIRED` |
| `GET /api/admin/stores` | `?status=OPEN\|CLOSED&q=&page=` | `storeId, storeName, categoryCodes, ownerUserId, ownerName, open, menuCount, createdAt`. `q`는 가게·사장님 이름. `counts`는 `all, open, closed` |
| `GET /api/admin/stores/{storeId}` | — | 가게 정보, `menus[]`, `recentOrders[]`(최근 5건) |

- `orderedAt`은 결제 시각, 없으면 주문 생성 시각이다.
- 로그인 이력의 이메일·IP는 서버에서 가려서 내려준다. 가입하지 않은 이메일은 주소를 저장하지 않아 `null`이다. 운영자가 조회한 사실은 기록하지 않는다.

## 공통 코드 (ADR [0036](../adr/0036-common-code-admin.md))

관리 대상은 `STORE_CATEGORY`·`REJECT_REASON`·`CANCEL_REASON`뿐이다. 다른 묶음은 `NOT_FOUND`(404). 항목 조회는 `GET /api/codes/{groupCode}`를 쓴다. 삭제와 묶음 추가는 없다.

| 메서드·경로 | 요청 | 응답 |
| --- | --- | --- |
| `GET /api/admin/codes` | — | `[{ groupCode, groupName, count }]`. `count`는 사용 안 함 포함 |
| `POST /api/admin/codes/{groupCode}` | `{ code, codeName }`, `Idempotency-Key` 필수 | 추가한 항목 `{ code, codeName, use }`. 맨 뒤에 사용 상태로 넣는다 |
| `PATCH /api/admin/codes/{groupCode}/{code}` | `{ codeName?, use? }` | 바뀐 항목 |
| `PUT /api/admin/codes/{groupCode}/order` | `{ codes: [] }` (전체) | 새 순서의 항목 목록 |

| 규칙 | 실패 |
| --- | --- |
| 코드 값 `^[A-Z][A-Z0-9_]{0,29}$`, 추가할 때만 정한다 | `INVALID_INPUT` |
| 코드 값은 묶음 안에서 하나 | `CODE_DUPLICATED` (409) |
| 이름은 앞뒤 공백을 지우고 1~50자 | `INVALID_INPUT` |
| 사용 중인 마지막 항목은 끌 수 없다 | `CODE_LAST_ACTIVE` (409) |
| 순서 목록이 지금 항목과 같아야 한다 | `CODE_LIST_CHANGED` (409) |

작업 기록은 `CODE_CREATE`·`CODE_UPDATE`(묶음 `SETTING`). 바뀐 것이 없으면 남기지 않는다.

## 시스템 설정과 작업 기록 (ADR [0031](../adr/0031-system-setting-audit-log.md))

모두 `ADMIN` 전용이다.

| 메서드·경로 | 요청 | 응답 |
| --- | --- | --- |
| `GET /api/admin/settings` | — | `[{ settingKey, settingName, settingDescription, settingValue, updatedAt, updatedByName }]`. 처음 값이면 `updatedAt`·`updatedByName`은 `null` |
| `PUT /api/admin/settings/{key}` | `{ value }` | 바뀐 설정 1건. 모르는 키는 `NOT_FOUND`(404), 범위 밖 값은 `INVALID_INPUT`(400). 같은 값이면 바꾸지 않고 기록도 없다 |
| `GET /api/admin/audits` | `?type=ACCOUNT\|MAIL\|NOTICE\|ORDER\|SETTING&q=&from=&to=&page=` | 로그인 이력과 같은 목록 모양. 항목 `auditLogId, createdAt, adminName, action, actionLabel, targetName, detail, maskedIp`, `counts`는 `all, account, mail, notice, order, setting`. `q`는 운영자 이름·대상 부분 검색 |

| 설정 키 | 값 | 쓰는 곳 |
| --- | --- | --- |
| `MAIL_DAILY_LIMIT` | 정수 1~2,000 (처음 400) | 캠페인 보내기·실패 다시 보내기의 하루(최근 24시간) 한도 |
| `ADMIN_OTP_ENABLED` | `Y`·`N` (처음 `N`) | 운영자 로그인의 2차 인증 (ADR [0033](../adr/0033-admin-otp.md)). 켤 때 내 인증 앱이 없으면 `OTP_NOT_REGISTERED`(409) |
| `ADMIN_IDLE_MINUTES` | 정수 10~480 (처음 60) | 운영자 자동 로그아웃 시간(분) (ADR [0035](../adr/0035-admin-idle-logout-password-expiry.md)) |

### 접속 IP 관리 (ADR [0045](../adr/0045-admin-ip-access.md))

마스터 전용이다.

| 메서드·경로 | 요청 | 응답 |
| --- | --- | --- |
| `GET /api/admin/ip-access` | — | `{ enabled, updatedAt, updatedByName, myIp, myIpListed, items: [{ allowedIpId, ip, memo, addedByName, addedAt, mine }] }` |
| `POST /api/admin/ip-access/ips` (`Idempotency-Key`) | `{ ip, memo }` (메모 30자) | `null`. 형식이 틀리거나 너무 넓으면 `INVALID_INPUT`(400), 이미 있으면 `IP_DUPLICATED`(409) |
| `DELETE /api/admin/ip-access/ips/{allowedIpId}` | — | `null`. 켜져 있고 내 IP가 든 항목이면 `IP_IN_USE`(409) |
| `PUT /api/admin/ip-access/enabled` | `{ enabled }` | `null`. 켤 때 내 IP가 목록에 없으면 `IP_NOT_LISTED`(409) |

켜져 있으면 허용하지 않은 IP의 운영자 요청은 모두 `IP_NOT_ALLOWED`(403, `details.clientIp`)다.

### 내 인증 앱 연결

| 메서드·경로 | 요청 | 응답 |
| --- | --- | --- |
| `GET /api/admin/otp` | — | `{ registered }` |
| `POST /api/admin/otp/setup` | — | `{ otpauthUri, secretKey }` |
| `POST /api/admin/otp/confirm` | `{ code }` | `{ recoveryCodes[10], user: null }`. 로그인한 세션은 그대로 |

연결이 이미 있으면 `setup`·`confirm`은 `FORBIDDEN`이다. 코드가 틀리면 로그인과 같이 `OTP_MISMATCH`를 세고 잠근다.

작업 기록에는 고치거나 지우는 API가 없다. 남기는 작업: 사장님 등록, 설정 링크 재발송, 계정 정지, 정지 해제, 템플릿 등록·수정·삭제, 메일 보내기, 실패 다시 보내기, 캠페인 삭제, 엑셀 다운로드(확인 필요한 명단·주문 조회, 받을 때마다 1건이고 기록에 실패하면 파일도 주지 않는다), 설정 변경, 접속 IP 추가·삭제, 인증 앱 연결, 복구 코드 로그인. 캠페인 초안 저장·미리보기·테스트 발송은 남기지 않는다. `detail`은 적을 것이 없으면 `null`이다.

## 공지·이벤트 (ADR [0032](../adr/0032-notice.md))

| 메서드·경로 | 요청 | 응답 |
| --- | --- | --- |
| `GET /api/admin/notices` | `?status=ACTIVE\|SCHEDULED\|ENDED&page=` | 목록 모양. 항목 `noticeId, noticeType, noticeAudience, noticeTitle, startsAt, endsAt, important, status, authorName`, `counts`는 `total, active, scheduled, ended`. 게시 중 → 예정 → 종료 순 |
| `GET /api/admin/notices/{id}` | — | `noticeId, noticeType, noticeAudience, noticeTitle, bodyHtml, startsAt, endsAt, popup, important, imageUrl, version, files: [{attachFileId, fileName, fileSize}]` |
| `POST /api/admin/notices` | 아래 본문, `Idempotency-Key` | 상세 |
| `PUT /api/admin/notices/{id}` | 아래 본문 + `version` | 상세. 그사이 다른 운영자가 고쳤으면 `NOTICE_CHANGED`(409) |
| `DELETE /api/admin/notices/{id}` | — | `null`. 행과 파일은 남기고 `use_yn='N'` |
| `PUT /api/admin/notices/{id}/image` | multipart `file` | 상세 (메뉴 사진과 같은 검사) |
| `DELETE /api/admin/notices/{id}/image` | — | 상세. 연결만 끊는다 |
| `POST /api/admin/notices/{id}/files` | multipart `file` 1개, `Idempotency-Key` | 새 파일 ID(숫자). 6번째·형식 오류는 400, 10MB 초과는 `FILE_TOO_LARGE`(413) |
| `DELETE /api/admin/notices/{id}/files/{fileId}` | — | 상세. 그 공지의 파일이 아니면 404 |
| `GET /api/admin/notices/{id}/files/{fileId}` | — | 파일 (`attachment`, `nosniff`, `no-store`) |
| `GET /api/owner/notices/{id}/files/{fileId}` (`OWNER`) | — | 파일. 지금 목록에서 볼 수 있는 공지가 아니면 404 |
| `GET /api/owner/notices/unread-count` (`OWNER`) | — | 안 읽은 공지 수(숫자). 시작했고 끝나지 않은 것만 |
| `PUT /api/owner/notices/{id}/read` (`OWNER`) | — | `null`. 여러 번 불러도 같다. 볼 수 없는 공지는 404 |
| `PUT /api/owner/notices/read-all` (`OWNER`) | — | `null`. 안 읽은 공지를 모두 읽음으로 |
| `GET /api/owner/notices` (`OWNER`) | `?page=` | 게시를 시작한 사장님·모두 대상 공지(종료 포함). 항목 `noticeId, noticeType, noticeTitle, bodyHtml, startsAt, important, ended, imageUrl, unread, files` |
| `GET /api/owner/notices/popups` (`OWNER`) | — | 게시 중이고 모달인 공지 최대 5개(중요 먼저, 최근 시작 순) |

- 본문: `noticeType`(`NOTICE`·`EVENT`), `noticeAudience`(`OWNER`·`CUSTOMER`·`ALL`), `noticeTitle`(100자), `bodyHtml`(20,000자), `startsAt`·`endsAt`(오프셋 있는 ISO 8601, 끝이 더 뒤), `popup`, `important`.
- `bodyHtml`은 저장할 때 정화한다. 남는 태그는 `p h2 strong em u ul ol li br a`, 링크는 http(s)만(새 창), 정렬은 왼쪽·가운데만. 글자가 없으면 `INVALID_INPUT`(400).
- 없는 공지·삭제한 공지는 `NOTICE_NOT_FOUND`(404).
- 작업 기록: 등록·수정·삭제. 사진 올리기·빼기는 남기지 않는다.

## 운영자 권한과 메뉴 (ADR [0037](../adr/0037-admin-role-menu.md))

### API별 필요 메뉴

| 경로 | 필요 |
| --- | --- |
| `/api/admin/owners/**`, `/api/admin/users/**` | 사장님 관리 |
| `/api/admin/stores/**` | 가게 조회 |
| `/api/admin/orders/**` | 주문 조회 |
| `/api/admin/mail/**` | 메일 관리 |
| `/api/admin/notices/**` | 공지·이벤트 |
| `/api/admin/logins` | 로그인 이력 |
| `/api/admin/audits` | 작업 기록 |
| `/api/admin/codes/**` | 공통 코드 |
| `/api/admin/staff/**`, `/api/admin/roles/**` | 운영자·권한 |
| `/api/admin/menus/**` | 운영자·권한 + 마스터 |
| `/api/admin/settings`, `/api/admin/otp/**` | 시스템 설정(마스터 전용) |
| `/api/admin/ip-access/**` | 접속 IP 관리(마스터 전용) |
| `/api/admin/me/menus` | 운영자면 누구나 |

### API

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/admin/me/menus` | — | `{ roleName, master, groups: [{ groupName, menus: [{ menuCode, menuName }] }], menuNames }` |
| `GET /api/admin/staff` | `?status=&roleId=&q=&page=` (`q`는 이름) | `{ items, page, totalPages, totalCount, counts }`. 이메일은 가린 값 |
| `GET /api/admin/staff/{userId}` | — | 운영자 1명 |
| `POST /api/admin/staff` (`Idempotency-Key`) | `{ userName, email, roleId }` | `{ userId, userName, mailSent, setupUrl? }`. 링크는 `/admin/password/setup` |
| `POST /api/admin/staff/{userId}/password-setup-link` (`Idempotency-Key`) | — | 위와 같음. 비밀번호를 정하기 전 계정만 |
| `PUT /api/admin/staff/{userId}/role` | `{ roleId }` | `null` |
| `POST /api/admin/staff/{userId}/suspend` · `/activate` | — | `null`. 정지하면 바로 로그아웃 |
| `GET /api/admin/roles` | — | `{ roles, menuGroups, levels }` |
| `POST /api/admin/roles` (`Idempotency-Key`) | `{ roleName, level, menuCodes }` | 새 `roleId` |
| `PUT /api/admin/roles/{roleId}` · `DELETE` | 위와 같음 · — | `null`. 쓰는 운영자가 있으면 `ROLE_IN_USE`(409) |
| `GET /api/admin/menus` | — | 묶음과 메뉴 목록 |
| `PUT /api/admin/menus/order` | `{ groups: [{ groupCode, menuCodes }] }` | `null` |
| `PATCH /api/admin/menus/groups/{groupCode}` | `{ groupName }` | `null` |
| `PATCH /api/admin/menus/{menuCode}` | `{ menuName?, used? }` | `null`. 운영자·권한과 시스템 설정은 숨길 수 없다 |

- 볼 수 없는 운영자·권한은 `NOT_FOUND`(404), 볼 수는 있지만 바꿀 수 없으면 `FORBIDDEN`(403).
- 사장님 API로 운영자를, 운영자 API로 사장님을 부르면 404.
