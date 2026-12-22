/** 값이 없는(undefined·빈 문자열) 항목을 뺀 쿼리 문자열. */
export function queryString(
    params: Record<string, string | number | undefined>,
): string {
    const search = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== "") {
            search.set(key, String(value));
        }
    });
    return search.toString();
}
