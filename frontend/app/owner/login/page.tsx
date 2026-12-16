import { EmailLoginForm } from "@/components/layout/EmailLoginForm";
import { SERVICE_NAME } from "@/lib/constants/service";

/**
 * 사장님 로그인 화면 (O1). "/owner/login" 경로.
 */
export default function OwnerLoginPage() {
    return (
        <EmailLoginForm
            eyebrow={`${SERVICE_NAME} 사장님`}
            title="사장님 계정으로 로그인"
            expectedRole="OWNER"
            successPath="/owner"
            wrongRoleMessage="사장님 계정으로 로그인해 주세요"
            forgotPasswordHelp="운영자에게 비밀번호 재설정을 요청해 주세요"
        />
    );
}
