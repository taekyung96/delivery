import Link from "next/link";
import { Suspense } from "react";
import { Logo } from "@/components/common/Logo";
import { SocialLoginButtons } from "@/components/layout/SocialLoginButtons";

/**
 * 손님 간편 로그인 화면 (S3). "/login" 경로. 시안: Login.dc.html.
 * 모바일은 전체 화면, md 이상은 bg-bg-subtle 위 가운데 카드(사장님 로그인 카드와 같은 폭 규칙).
 */
export default function CustomerLoginPage({
    searchParams,
}: {
    searchParams: Promise<{ error?: string }>;
}) {
    return (
        <main className="flex flex-1 flex-col bg-white md:items-center md:justify-center md:bg-bg-subtle md:p-6">
            <div className="flex w-full flex-1 flex-col md:max-w-100 md:flex-none md:rounded-3xl md:border md:border-border-default md:bg-white md:py-10">
                <div className="flex flex-1 flex-col justify-center gap-3 px-6">
                    <Logo size="large" />
                    <h1 className="text-title-2 font-bold text-text-primary">
                        간편 로그인으로
                        <br />
                        바로 주문해요
                    </h1>
                    <p className="text-body text-text-secondary">
                        자주 쓰는 계정 하나면 충분해요
                    </p>
                </div>
                {/* searchParams는 요청 시점에만 알 수 있어, 이 부분만 Suspense로 감싸 나머지는 그대로 미리 그려지게 한다 */}
                <Suspense fallback={null}>
                    <SocialLoginError searchParams={searchParams} />
                </Suspense>
                <SocialLoginButtons />
                <p className="px-6 pt-4 text-center text-caption text-text-tertiary">
                    시작하면 <span>이용약관</span>과{" "}
                    <span>개인정보 처리방침</span>에 동의하게 돼요
                </p>
                <div className="flex justify-center px-6 pt-3 pb-8">
                    <Link
                        href="/owner/login"
                        className="inline-flex min-h-11 items-center text-label font-medium text-text-secondary"
                    >
                        사장님이신가요? 사장님 로그인
                    </Link>
                </div>
            </div>
        </main>
    );
}

/**
 * `?error=social`이면 간편 로그인 실패 안내를 버튼 위에 보여 준다(S6).
 */
async function SocialLoginError({
    searchParams,
}: {
    searchParams: Promise<{ error?: string }>;
}) {
    const { error } = await searchParams;
    if (error !== "social") {
        return null;
    }
    return (
        <p
            role="alert"
            className="px-6 pb-3 text-center text-label text-danger-text"
        >
            로그인하지 못했어요. 다시 시도해 주세요
        </p>
    );
}
