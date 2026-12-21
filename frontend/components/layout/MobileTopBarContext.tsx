"use client";

import {
    createContext,
    useContext,
    useEffect,
    useState,
    type ReactNode,
} from "react";

/**
 * 화면이 모바일 위쪽 바에 바라는 모양. 비우면 `AppMobileTopBar`는 기존처럼
 * 햄버거 + 메뉴에서 고른 제목을 그대로 쓴다.
 */
export interface MobileTopBarConfig {
    /** 있으면 메뉴 제목 대신 이 값을 보여준다(문자열 또는 이름+배지 같은 조합). */
    title?: ReactNode;
    /** 있으면 햄버거 대신 "뒤로" 화살표를 보여주고 이 경로로 이동한다. */
    backHref?: string;
    /** 제목 오른쪽에 둘 버튼 등. */
    action?: ReactNode;
}

interface MobileTopBarContextValue {
    config: MobileTopBarConfig | null;
    setConfig: (config: MobileTopBarConfig | null) => void;
}

const MobileTopBarContext = createContext<MobileTopBarContextValue | null>(
    null,
);

/**
 * 모바일 위쪽 바를 화면이 커스터마이즈할 수 있게 하는 채널. 역할 레이아웃이 트리 꼭대기에서
 * 한 번 감싸고, 화면은 `useMobileTopBar`로 값을 등록한다. 아무 화면도 등록하지 않으면
 * `useMobileTopBarConfig`가 null을 돌려줘 `AppMobileTopBar`가 기존 동작(햄버거+메뉴 제목)을 그대로 쓴다.
 */
export function MobileTopBarProvider({ children }: { children: ReactNode }) {
    const [config, setConfig] = useState<MobileTopBarConfig | null>(null);
    return (
        <MobileTopBarContext.Provider value={{ config, setConfig }}>
            {children}
        </MobileTopBarContext.Provider>
    );
}

/** `AppMobileTopBar`가 현재 설정을 읽을 때 쓴다. Provider 밖이거나 아무도 등록하지 않았으면 null. */
export function useMobileTopBarConfig(): MobileTopBarConfig | null {
    return useContext(MobileTopBarContext)?.config ?? null;
}

/**
 * 화면이 모바일 위쪽 바를 커스터마이즈할 때 쓴다(뒤로가기·제목·오른쪽 버튼). 화면을 떠나면
 * (언마운트) 자동으로 지워 다음 화면이 기본값으로 돌아가게 한다.
 * `title`·`action`에 JSX를 넘길 때는 호출하는 쪽에서 `useMemo`로 고정해야 한다(매 렌더 새 객체면 무한 갱신).
 */
export function useMobileTopBar(config: MobileTopBarConfig): void {
    const ctx = useContext(MobileTopBarContext);
    const setConfig = ctx?.setConfig;

    useEffect(() => {
        setConfig?.(config);
        return () => setConfig?.(null);
        // config 객체 자체가 아니라 각 값으로 비교한다 — 호출부가 객체 리터럴을 넘겨도 값이 같으면 다시 등록하지 않는다
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [setConfig, config.title, config.backHref, config.action]);
}
