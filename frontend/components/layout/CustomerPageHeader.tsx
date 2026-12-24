import Link from "next/link";
import { BackIcon } from "@/components/layout/CustomerIcons";

/** 손님 화면 머리 줄: 뒤로가기 + 제목. PC는 본문 안 큰 제목이 된다. */
export function CustomerPageHeader({
    title,
    backHref,
}: {
    title: string;
    backHref: string;
}) {
    return (
        <div className="flex h-14 shrink-0 items-center gap-1 px-2 lg:h-auto lg:gap-2 lg:px-0 lg:pt-8 lg:pb-2">
            <Link
                href={backHref}
                aria-label="뒤로"
                className="flex size-11 shrink-0 items-center justify-center"
            >
                <BackIcon />
            </Link>
            <h1 className="text-subheading font-bold lg:text-title-1">
                {title}
            </h1>
        </div>
    );
}
