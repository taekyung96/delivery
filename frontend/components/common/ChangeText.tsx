/**
 * 앞 기간 대비 증감 문구. 색이 아니라 ▲▼와 글자로 뜻을 전한다.
 * @param prefix 비교 대상 (예: "이전 7일보다")
 * @param rate 서버가 준 증감 %. 비교할 값이 없으면 null
 */
export function ChangeText({
    prefix,
    rate,
}: {
    prefix: string;
    rate: number | null;
}) {
    if (rate === null) {
        return "비교할 매출이 없어요";
    }
    return (
        <>
            {prefix}{" "}
            <strong className="whitespace-nowrap text-text-primary">
                {rate === 0
                    ? "같아요"
                    : `${rate > 0 ? "▲" : "▼"} ${Math.abs(rate)}% ${rate > 0 ? "늘었어요" : "줄었어요"}`}
            </strong>
        </>
    );
}
