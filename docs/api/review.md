# 손님 리뷰 API

결정 배경은 [ADR 0043](../adr/0043-customer-review.md)에 있다. `/api/my/**`는 `CUSTOMER` 권한이 필요하고 본인 것만 다룬다.

| 메서드·경로 | 권한 | 요청 | 응답 `data` |
| --- | --- | --- | --- |
| `GET /api/my/reviews/writable` | `CUSTOMER` | — | `{ orderNo, storeId, storeName, storeImageUrl, itemSummary, orderedAt }[]` — 최근 완료 순서 |
| `GET /api/my/reviews?page=` | `CUSTOMER` | 0부터, 20개씩 | `{ items: MyReview[], page, totalPages, totalCount }` — 최근 작성 순서 |
| `GET /api/my/reviews/{reviewId}` | `CUSTOMER` | — | `MyReview` |
| `POST /api/my/reviews` | `CUSTOMER` | `{ orderNo, rating, content }` | `{ reviewId }` |
| `PUT /api/my/reviews/{reviewId}` | `CUSTOMER` | `{ rating, content }` | — |
| `DELETE /api/my/reviews/{reviewId}` | `CUSTOMER` | — | — |
| `GET /api/stores/{storeId}/reviews?page=` | 모두 | 0부터, 20개씩 | `{ items: StoreReview[], page, totalPages, totalCount, counts }` |

- `MyReview`: `reviewId, storeId, storeName, storeImageUrl, itemSummary, orderedAt, rating, content, writtenAt`
- `StoreReview`: `reviewId, userName, rating, content, itemSummary, writtenAt`. `userName`은 첫 글자만 보인다(`김**`)
- `counts`: `{ averageRating, ratingCounts }` — 평균은 소수 첫째 자리까지, 리뷰가 없으면 `null`. `ratingCounts`는 `"1"`~`"5"`별 개수
- `rating`은 1~5, `content`는 앞뒤 공백을 뗀 10~500자
- `POST`는 `Idempotency-Key` 헤더가 필요하다(ADR 0021).
- `GET /api/stores`, `GET /api/stores/{storeId}`는 가게 정보와 같은 단계에 `averageRating`, `reviewCount`를 더해 준다.

## 오류

| 코드 | HTTP | 상황 |
| --- | --- | --- |
| `REVIEW_NOT_WRITABLE` | 409 | 조리 완료가 아니거나 7일이 지난 주문, 테스트 주문, 남의 주문, 이미 리뷰를 쓴(지운 것 포함) 주문 |
| `REVIEW_NOT_FOUND` | 404 | 없거나 지운 리뷰, 다른 손님의 리뷰 |
| `INVALID_INPUT` | 400 | 별점이나 글자 수가 규칙에 맞지 않는다 |
