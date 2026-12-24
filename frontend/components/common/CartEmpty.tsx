import Link from "next/link";
import { buttonClass } from "@/components/common/Button";
import { EmptyState } from "@/components/common/EmptyState";
import { CartIcon } from "@/components/layout/CustomerIcons";

/** 빈 장바구니 안내. */
export function CartEmpty({ className }: { className?: string }) {
    return (
        <EmptyState
            plain
            className={className}
            icon={<CartIcon className="size-8" />}
            title="장바구니가 비어 있어요"
            description="먹고 싶은 메뉴를 담아 보세요"
            action={
                <Link href="/" className={buttonClass("secondary", "medium")}>
                    가게 보러 가기
                </Link>
            }
        />
    );
}
