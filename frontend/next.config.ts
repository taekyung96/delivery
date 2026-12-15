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

        const apiInternalUrl =
            process.env.API_INTERNAL_URL ?? "http://localhost:8080";

        return [
            {
                source: "/api/:path*",
                destination: `${apiInternalUrl}/api/:path*`,
            },
        ];
    },
};

export default nextConfig;
