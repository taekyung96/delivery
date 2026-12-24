import Link from "next/link";
import { Button, LINK_BUTTON_CLASS } from "@/components/common/Button";
import { EmptyState } from "@/components/common/EmptyState";

/** 손님 화면의 불러오기 실패 안내 (LoadError 시안). notFound가 있으면 다시 시도 대신 없는 대상 안내를 보여준다. */
export function LoadError({
    onRetry,
    notFound,
}: {
    onRetry: () => void;
    notFound?:
        | {
              title: string;
              description: string;
              href: string;
              linkLabel: string;
          }
        | false;
}) {
    return (
        <div role="alert" className="flex flex-1 flex-col">
            <EmptyState
                plain
                icon={
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-8"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                    >
                        <circle cx="12" cy="12" r="9" />
                        <path d="M12 7.5v5.5M12 16.5v.01" />
                    </svg>
                }
                title={notFound ? notFound.title : "정보를 불러오지 못했어요"}
                description={
                    notFound
                        ? notFound.description
                        : "인터넷 연결을 확인하고 다시 시도해 주세요"
                }
                action={
                    notFound ? (
                        <Link
                            href={notFound.href}
                            className={LINK_BUTTON_CLASS}
                        >
                            {notFound.linkLabel}
                        </Link>
                    ) : (
                        <Button size="medium" onClick={onRetry}>
                            다시 시도
                        </Button>
                    )
                }
            />
        </div>
    );
}
