import { EmailLoginForm } from "@/components/layout/EmailLoginForm";

/**
 * 운영자 로그인 화면. "/admin/login" 경로.
 */
export default function AdminLoginPage() {
    return (
        <EmailLoginForm
            roleLabel="운영자"
            title="운영자 계정으로 로그인"
            expectedRole="ADMIN"
            successPath="/admin"
            wrongRoleMessage="운영자 계정으로 로그인해 주세요"
        />
    );
}
