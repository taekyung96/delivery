"use client";

import { useRouter } from "next/navigation";
import { BackIcon } from "@/components/layout/CustomerIcons";

/** 바로 전 화면으로 돌아가는 버튼. 전 화면이 없으면 홈으로 간다. */
export function HistoryBackButton() {
    const router = useRouter();
    return (
        <button
            type="button"
            aria-label="뒤로"
            onClick={() =>
                window.history.length > 1 ? router.back() : router.push("/")
            }
            className="flex size-11 shrink-0 items-center justify-center"
        >
            <BackIcon />
        </button>
    );
}
