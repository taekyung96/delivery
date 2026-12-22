import localFont from "next/font/local";

/**
 * 디자인 시안 기준 글꼴(Pretendard, 가변 글꼴·SIL OFL). `--font-pretendard` CSS 변수로 내보내
 * globals.css의 `--font-sans`에서 맨 앞에 둔다. 대체 글꼴은 Noto Sans KR·system-ui (F1).
 */
export const pretendard = localFont({
    src: "./PretendardVariable.woff2",
    display: "swap",
    weight: "45 920",
    variable: "--font-pretendard",
});
