# 손님 리뷰 (내 정보 2차)

- 시안: `MyReviews`·`ReviewWrite`·`StoreReviews.dc.html`, `MyPage`(내 리뷰 줄), 규칙 메모 `cReviewRule`
- 범위: 쓰기·수정·삭제, 내 리뷰, 가게 리뷰, 가게 목록·상세의 평균 별점
- 제외: 사진, 사장님 답글, 신고·숨김

## 백엔드

- `V30` `tb_review`: 주문당 1개(`order_id` unique). 지우면 `use_yn='N'`으로 남기고 내용은 비운다
- 쓸 수 있는 조건은 `ReviewMapper.xml`의 `reviewable` 한 곳: 내 주문, 조리 완료, 7일 안, 테스트 아님, 리뷰 없음
- `/api/my/reviews`(손님), `GET /api/stores/{storeId}/reviews`(공개)
- `GET /api/stores`, `/{storeId}`에 `averageRating`·`reviewCount`

## 프론트

- `/my/reviews`(쓴 리뷰), `/my/reviews/writable`(쓸 수 있는 리뷰), `/my/reviews/new/{orderNo}`, `/my/reviews/{reviewId}`, `/stores/{storeId}/reviews`
- 주문 내역의 쓸 수 있는 주문에 "리뷰 쓰기"

## 확인

- [x] 백엔드 `build`, `integrationTest`
- [x] 프론트 `lint`, `build`
- [x] 390·1280px 시안 대조
