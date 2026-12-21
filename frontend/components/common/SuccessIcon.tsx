/**
 * 비밀번호 변경·설정 완료 화면에 쓰는 성공 아이콘. 연한 초록 원 안에 진한 초록 원 + 흰 체크.
 */
export function SuccessIcon() {
    return (
        <svg width="48" height="48" viewBox="0 0 48 48" aria-hidden="true">
            <circle cx="24" cy="24" r="24" className="fill-success-surface" />
            <circle cx="24" cy="24" r="16" className="fill-success" />
            <path
                d="M17 24.5l5 5 9-10"
                strokeWidth="3"
                fill="none"
                strokeLinecap="round"
                strokeLinejoin="round"
                className="stroke-white"
            />
        </svg>
    );
}
