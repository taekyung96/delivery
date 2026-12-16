import { Logo } from "@/components/common/Logo";
import { LogoutButton } from "@/components/layout/LogoutButton";

interface AccountBarProps {
    nickname: string;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
}

/**
 * 역할 화면 상단 바. 왼쪽에 로고, 오른쪽에 계정 표시와 로그아웃 버튼.
 */
export function AccountBar({ nickname, loginPath }: AccountBarProps) {
    return (
        <header className="flex items-center justify-between gap-4 border-b border-border-default bg-white px-4 py-3">
            <Logo size="small" />
            <div className="flex items-center gap-3">
                {/* 닉네임이 "사장님"처럼 "님"으로 끝날 수 있어 호칭을 덧붙이지 않는다 */}
                <span className="text-label text-text-secondary">
                    {nickname}
                </span>
                <LogoutButton variant="button" loginPath={loginPath} />
            </div>
        </header>
    );
}
