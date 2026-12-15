/**
 * 금액(원 단위 정수)을 "23,000원" 형태의 문자열로 바꾼다.
 */
export function formatPrice(amount: number): string {
    return `${amount.toLocaleString("ko-KR")}원`;
}
