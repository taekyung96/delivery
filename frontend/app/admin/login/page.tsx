import { EmailLoginForm } from "@/components/layout/EmailLoginForm";
import { SERVICE_NAME } from "@/lib/constants/service";

/**
 * 운영자 로그인 화면. "/admin/login" 경로.
 */
export default function AdminLoginPage() {
    return (
        <EmailLoginForm
            eyebrow={`${SERVICE_NAME} 운영자`}
            title="운영자 계정으로 로그인"
            expectedRole="ADMIN"
            successPath="/admin"
            wrongRoleMessage="운영자 계정으로 로그인해 주세요"
        />
    );
}
