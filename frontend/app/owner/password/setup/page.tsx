import { Suspense } from "react";
import { PasswordSetupForm } from "@/components/layout/PasswordSetupForm";

// 토큰 확인 전에는 화면을 그리지 않아 instant 검증에서 뺀다. 공개 화면이라 로그인 확인은 하지 않는다.
export const instant = false;

/**
 * 사장님 비밀번호 설정 화면 (O8). "/owner/password/setup?token=…" 경로. 로그인하지 않아도 들어올 수 있다.
 */
export default function OwnerPasswordSetupPage({
    searchParams,
}: {
    searchParams: Promise<{ token?: string }>;
}) {
    return (
        // searchParams는 요청 시점에만 알 수 있어, 이 부분만 Suspense로 감싼다 ((customer)/login/page.tsx와 같은 패턴)
        <Suspense fallback={null}>
            <PasswordSetupToken searchParams={searchParams} />
        </Suspense>
    );
}

async function PasswordSetupToken({
    searchParams,
}: {
    searchParams: Promise<{ token?: string }>;
}) {
    const { token } = await searchParams;
    return <PasswordSetupForm audience="owner" token={token ?? ""} />;
}
