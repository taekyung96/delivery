import { EmailLoginForm } from "@/components/layout/EmailLoginForm";

/**
 * 사장님 로그인 화면 (O1). "/owner/login" 경로.
 */
export default function OwnerLoginPage() {
    return (
        <EmailLoginForm
            title="사장님 로그인"
            expectedRole="OWNER"
            successPath="/owner"
            wrongRoleMessage="사장님 계정으로 로그인해 주세요"
        />
    );
}
