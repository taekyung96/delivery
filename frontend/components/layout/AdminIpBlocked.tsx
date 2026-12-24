"use client";

import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { AuthCard } from "@/components/layout/AuthCard";

/** 허용하지 않은 IP로 운영자 페이지에 접속했을 때의 안내 화면 (ADR 0045). */
export function AdminIpBlocked({
    clientIp,
    onRetry,
}: {
    clientIp: string;
    onRetry: () => void;
}) {
    return (
        <AuthCard>
            <div className="flex items-center gap-2">
                <Logo />
                <span className="text-label text-text-secondary">운영자</span>
            </div>
            <div role="alert" className="flex flex-col gap-2">
                <h1 className="text-title-2 font-bold text-text-primary">
                    이 IP에서는 접속할 수 없어요
                </h1>
                <p className="text-body-sm break-keep text-text-secondary">
                    운영자 페이지는 허용한 IP에서만 쓸 수 있어요. 마스터
                    운영자에게 아래 IP를 추가해 달라고 요청해 주세요.
                </p>
            </div>
            <div className="flex items-center justify-between gap-3 rounded-md bg-bg-muted p-4">
                <span className="shrink-0 text-label text-text-secondary">
                    지금 내 IP
                </span>
                <strong className="text-body break-all tabular-nums">
                    {clientIp}
                </strong>
            </div>
            <Button onClick={onRetry}>다시 확인</Button>
        </AuthCard>
    );
}
