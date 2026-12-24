/**
 * 금액(원 단위 정수)을 "23,000원" 형태의 문자열로 바꾼다.
 */
export function formatPrice(amount: number): string {
    return `${amount.toLocaleString("ko-KR")}원`;
}

/** 좁은 칸·그래프 축에 쓰는 줄임 표기: "1.5만", "62만", "1.2억". 1만 원 미만은 숫자 그대로. */
export function formatCompactAmount(amount: number): string {
    if (amount >= 100_000_000) {
        return `${Number((amount / 100_000_000).toFixed(1))}억`;
    }
    if (amount >= 100_000) {
        return `${Math.round(amount / 10_000).toLocaleString("ko-KR")}만`;
    }
    if (amount >= 10_000) {
        return `${Number((amount / 10_000).toFixed(1))}만`;
    }
    return amount.toLocaleString("ko-KR");
}
