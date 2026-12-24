import { ViewTransition, type ReactNode } from "react";

const TYPES = {
    "nav-forward": "nav-forward",
    "nav-back": "nav-back",
    default: "none",
};

/**
 * 목록과 상세 사이를 오갈 때 옆에서 밀려 들어오는 전환(모바일만, globals.css).
 * 링크의 transitionTypes가 nav-forward·nav-back일 때만 움직인다.
 */
export function PageSlide({ children }: { children: ReactNode }) {
    return (
        <ViewTransition enter={TYPES} exit={TYPES} default="none">
            <div className="flex flex-1 flex-col">{children}</div>
        </ViewTransition>
    );
}
