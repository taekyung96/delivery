import Link from "next/link";
import { Logo } from "@/components/common/Logo";
import { StreetScene } from "@/components/layout/StreetScene";

const LINK_CLASS = "flex min-h-11 items-center";

/** 손님 화면 푸터: 거리 그림, 서비스 소개, 약관 링크. */
export function CustomerFooter({ className }: { className: string }) {
    return (
        <footer className={className}>
            <div className="mx-auto w-full max-w-300 px-6 pt-6">
                <StreetScene />
            </div>
            <div className="bg-primary-surface text-text-secondary">
                <div className="mx-auto flex w-full max-w-300 flex-col items-center gap-1 px-6 pt-5 pb-6 text-center md:items-stretch md:gap-2 md:text-left">
                    <div className="flex flex-col items-center gap-1 md:flex-row md:flex-wrap md:justify-between md:gap-x-8">
                        <div className="flex items-center gap-4">
                            <Logo size="sidebar" />
                            <span className="hidden text-label md:inline">
                                동네 맛집을 집 앞까지 배달해요
                            </span>
                        </div>
                        <nav
                            aria-label="약관과 문의"
                            className="flex flex-wrap justify-center gap-x-5 text-label"
                        >
                            <Link href="/terms" className={LINK_CLASS}>
                                이용약관
                            </Link>
                            <Link
                                href="/privacy"
                                className={`font-bold ${LINK_CLASS}`}
                            >
                                개인정보 처리방침
                            </Link>
                            <Link href="/terms#contact" className={LINK_CLASS}>
                                문의하기
                            </Link>
                        </nav>
                    </div>
                    <p className="text-caption">
                        공부용으로 만든 테스트 서비스예요.{" "}
                        <br className="md:hidden" />
                        실제 결제와 배달은 이루어지지 않아요.
                    </p>
                </div>
            </div>
        </footer>
    );
}
