import { LogoutButton } from "@/components/layout/LogoutButton";

interface AccountCardProps {
    userName: string;
    /** 이름 아래 한 줄 (예: "운영자 계정"). */
    roleLabel: string;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
}

/**
 * 사이드바 아래 계정 카드 — 이름 첫 글자 아바타, 이름·역할, 로그아웃 아이콘 버튼 (운영자 시안 2026-12-21).
 */
export function AccountCard({
    userName,
    roleLabel,
    loginPath,
}: AccountCardProps) {
    return (
        <div className="flex items-center gap-3 rounded-lg border border-border-default bg-white p-3">
            <span
                aria-hidden="true"
                className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary-subtle text-body font-bold text-primary"
            >
                {userName.trim().charAt(0)}
            </span>
            <span className="flex min-w-0 flex-1 flex-col">
                <strong className="truncate text-body-sm font-bold text-text-primary">
                    {userName}
                </strong>
                <span className="text-caption text-text-tertiary">
                    {roleLabel}
                </span>
            </span>
            <LogoutButton variant="icon" loginPath={loginPath} />
        </div>
    );
}
