import { PasswordChangeForm } from "@/components/layout/PasswordChangeForm";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

// 로그인 확인 전에는 PasswordChangeForm이 화면을 그리지 않아 instant 검증에서 뺀다.
// (main) 밖이지만 클라이언트에서 로그인을 확인하는 화면이라 다른 인증 화면과 똑같이 넣는다.
export const instant = false;

/**
 * 사장님 비밀번호 변경 화면 (O7). "/owner/password" 경로. `(main)` 레이아웃 밖이라 사이드바가 없다.
 */
export default function OwnerPasswordPage() {
    return (
        <PasswordChangeForm
            roleLabel="사장님"
            expectedRole="OWNER"
            loginPath={LOGIN_PATH.OWNER}
            continuePath="/owner/home"
        />
    );
}
