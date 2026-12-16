export interface PasswordRule {
    label: string;
    /** 지금 입력값이 이 규칙을 만족하는지. true면 초록 체크, false면 회색 빈 원으로 보여준다. */
    satisfied: boolean;
}

interface PasswordRuleChecklistProps {
    rules: PasswordRule[];
}

/**
 * 비밀번호 입력창 아래에 규칙 충족 여부를 실시간으로 보여주는 체크 목록.
 * 조합·길이 규칙은 `lib/utils/passwordPolicy`로 프론트에서 직접 계산하고,
 * 흔한 비밀번호·이메일 포함 금지처럼 서버에서만 아는 규칙은 호출하는 쪽이 서버 오류 문구로 따로 보여준다.
 */
export function PasswordRuleChecklist({ rules }: PasswordRuleChecklistProps) {
    return (
        <ul aria-label="비밀번호 규칙" className="flex flex-col gap-1">
            {rules.map((rule) => (
                <li
                    key={rule.label}
                    className={`flex items-center gap-1 text-caption ${rule.satisfied ? "text-success" : "text-text-tertiary"}`}
                >
                    {rule.satisfied ? (
                        <svg
                            width="16"
                            height="16"
                            viewBox="0 0 16 16"
                            aria-hidden="true"
                            className="shrink-0"
                        >
                            <circle
                                cx="8"
                                cy="8"
                                r="8"
                                className="fill-success"
                            />
                            <path
                                d="M4.5 8.2l2.2 2.2 4.8-4.8"
                                strokeWidth="1.8"
                                fill="none"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                                className="stroke-white"
                            />
                        </svg>
                    ) : (
                        <svg
                            width="16"
                            height="16"
                            viewBox="0 0 16 16"
                            aria-hidden="true"
                            className="shrink-0"
                        >
                            <circle
                                cx="8"
                                cy="8"
                                r="7.25"
                                fill="none"
                                strokeWidth="1.5"
                                className="stroke-border-strong"
                            />
                        </svg>
                    )}
                    {rule.label}
                </li>
            ))}
        </ul>
    );
}
