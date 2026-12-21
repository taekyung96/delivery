"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";

/**
 * 모바일 전용 경로(예: /owner/menu/new)를 768px 이상 화면에서 열면 다른 경로로 보낸다 (D8).
 * 사장님 메뉴의 모바일 추가·수정 화면이 태블릿·PC에서는 /owner/menu의 오른쪽 패널로 대신 열리기 때문이다.
 */
export function useDesktopRedirect(desktopHref: string): void {
    const router = useRouter();

    useEffect(() => {
        if (window.matchMedia("(min-width: 768px)").matches) {
            router.replace(desktopHref);
        }
    }, [desktopHref, router]);
}
