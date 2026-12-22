"use client";

import { createContext, useSyncExternalStore } from "react";

const STORAGE_KEY = "sidebar-collapsed";
const WIDE_QUERY = "(min-width: 1024px)";
const listeners = new Set<() => void>();
/** 이번 화면에서 누른 값. 저장소를 못 쓸 때도 유지된다. */
let choice: string | null = null;

/** 왼쪽 메뉴 안쪽 요소가 접힘 여부를 읽는다. 기본값(서랍)은 펼침. */
export const SidebarCollapsedContext = createContext(false);

function subscribe(listener: () => void) {
    listeners.add(listener);
    const wide = window.matchMedia(WIDE_QUERY);
    wide.addEventListener("change", listener);
    return () => {
        listeners.delete(listener);
        wide.removeEventListener("change", listener);
    };
}

/** 누른 선택이 있으면 그 값, 없으면 화면 폭 1024px 미만일 때 접힘. */
function isCollapsed(): boolean {
    let stored = choice;
    if (stored === null) {
        try {
            stored = localStorage.getItem(STORAGE_KEY);
        } catch {
            // 저장소를 못 쓰면 화면 폭을 따른다
        }
    }
    return stored === null
        ? !window.matchMedia(WIDE_QUERY).matches
        : stored === "true";
}

function toggle() {
    choice = String(!isCollapsed());
    try {
        localStorage.setItem(STORAGE_KEY, choice);
    } catch {
        // 저장이 막혀 있으면 이번 방문 동안만 기억한다
    }
    listeners.forEach((listener) => listener());
}

/** 왼쪽 메뉴 접힘 상태. 사장님·운영자가 같은 저장값을 쓴다. */
export function useSidebarCollapse() {
    const collapsed = useSyncExternalStore(subscribe, isCollapsed, () => false);
    return { collapsed, toggle };
}
