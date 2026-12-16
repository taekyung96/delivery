import type { NextConfig } from "next";

const nextConfig: NextConfig = {
    /* config options here */
    cacheComponents: true,
    partialPrefetching: true,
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
