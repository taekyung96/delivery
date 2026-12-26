import type { NextConfig } from "next";

/**
 * 실행할 수 있는 스크립트를 우리 것과 토스 결제, 카카오 주소 검색으로 제한한다 (ADR 0049).
 * 태그 속성에 적힌 스크립트(onerror 등)는 모두 막는다. unsafe-eval은 개발 서버에만 필요하다.
 */
const CONTENT_SECURITY_POLICY = [
    `script-src 'self' 'unsafe-inline' https://*.tosspayments.com https://t1.kakaocdn.net${process.env.NODE_ENV === "development" ? " 'unsafe-eval'" : ""}`,
    "script-src-attr 'none'",
    "object-src 'none'",
    "base-uri 'self'",
    "frame-ancestors 'none'",
].join("; ");

const nextConfig: NextConfig = {
    /* config options here */
    cacheComponents: true,
    partialPrefetching: true,
    poweredByHeader: false,
    // 다른 사이트가 우리 화면을 틀(iframe) 안에 넣지 못하게 하고, 외부로 나갈 때 주소의 경로를 숨긴다
    async headers() {
        return [
            {
                source: "/:path*",
                headers: [
                    {
                        key: "Content-Security-Policy",
                        value: CONTENT_SECURITY_POLICY,
                    },
                    { key: "X-Frame-Options", value: "DENY" },
                    { key: "X-Content-Type-Options", value: "nosniff" },
                    {
                        key: "Referrer-Policy",
                        value: "strict-origin-when-cross-origin",
                    },
                ],
            },
        ];
    },
    turbopack: {
        rules: {
            "*.css": {
                loaders: ["@tailwindcss/turbopack"],
                as: "*.css",
            },
        },
    },
    // 로컬 개발에서만 /api 요청을 Spring Boot로 넘긴다. 운영은 Nginx가 같은 역할을 한다.
    async rewrites() {
        if (process.env.NODE_ENV !== "development") {
            return [];
        }

        return [
            {
                source: "/api/:path*",
                destination: "http://localhost:8080/api/:path*",
            },
            {
                source: "/oauth2/:path*",
                destination: "http://localhost:8080/oauth2/:path*",
            },
            {
                source: "/login/oauth2/:path*",
                destination: "http://localhost:8080/login/oauth2/:path*",
            },
        ];
    },
};

export default nextConfig;
