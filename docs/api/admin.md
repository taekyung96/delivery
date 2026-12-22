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
