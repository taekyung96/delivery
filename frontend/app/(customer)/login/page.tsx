import Link from "next/link";
import { Suspense } from "react";
import { Logo } from "@/components/common/Logo";
import { SocialLoginButtons } from "@/components/layout/SocialLoginButtons";

/**
 * 손님 간편 로그인 화면 (S3). "/login" 경로.
 * 모바일 시안 Login.dc.html, 태블릿·PC(768px~) 시안 LoginWeb.dc.html(가운데 카드). 사장님 로그인 링크는 두지 않는다.
 */
export default function CustomerLoginPage({
    searchParams,
}: {
    searchParams: Promise<{ error?: string }>;
}) {
    return (
        <main className="flex flex-1 flex-col items-center bg-white md:justify-center md:bg-bg-subtle md:p-6">
            {/* 모바일(Login.dc.html): 제목 묶음이 남는 높이를 채우고 버튼은 아래. 768px 이상(LoginWeb.dc.html): 가운데 카드 */}
            <div className="flex w-full flex-1 flex-col md:max-w-100 md:flex-none md:gap-3 md:rounded-3xl md:border md:border-border-default md:bg-white md:px-4 md:py-10">
                <div className="flex flex-1 flex-col justify-center gap-3 px-6 md:flex-none md:gap-2 md:pb-5">
                    <div className="flex md:hidden">
                        <Logo size="large" />
                    </div>
                    <div className="hidden md:flex">
                        <Logo size="title" />
                    </div>
                    <h1 className="text-title-2 font-bold text-text-primary md:mt-2">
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
                <p className="px-6 pt-4 pb-8 text-center text-caption text-text-tertiary md:pt-1 md:pb-0">
                    시작하면{" "}
                    <Link
                        href="/terms"
                        className="text-text-secondary underline"
                    >
                        이용약관
                    </Link>
                    과{" "}
                    <Link
                        href="/privacy"
                        className="text-text-secondary underline"
                    >
                        개인정보 처리방침
                    </Link>
                    에 동의하게 돼요
                </p>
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
