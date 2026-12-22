"use client";

import { useEffect, useMemo, useState, type KeyboardEvent } from "react";
import { Button } from "@/components/common/Button";
import { Chip } from "@/components/common/Chip";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { FIELD_CLASS } from "@/components/common/TextField";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { fetchOwners } from "@/lib/api/adminOwner";
import { ApiError } from "@/lib/api/client";
import type {
    OwnerListResult,
    OwnerStatus,
    OwnerStatusCounts,
} from "@/types/adminOwner";
import { OwnerCardList } from "./OwnerCardList";
import { OwnerRegisterDialog } from "./OwnerRegisterDialog";
import { OwnersTable } from "./OwnersTable";

/** 상태 필터 칩 순서·라벨. value가 null이면 "전체"(상태 파라미터 없이 호출). */
const STATUS_FILTERS: { value: OwnerStatus | null; label: string }[] = [
    { value: null, label: "전체" },
    { value: "ACTIVE", label: "사용 중" },
    { value: "PENDING", label: "비밀번호 설정 전" },
    { value: "SUSPENDED", label: "정지" },
];

function countFor(
    value: OwnerStatus | null,
    counts: OwnerStatusCounts,
): number {
    if (value === null) {
        return counts.all;
    }
    if (value === "ACTIVE") {
        return counts.active;
    }
    if (value === "PENDING") {
        return counts.pending;
    }
    return counts.suspended;
}

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

/**
 * 사장님 관리 화면 본문. "/admin/owners" 경로. 상태 필터·검색·표(태블릿·PC)/카드(모바일)·페이지,
 * 등록 대화상자를 다룬다 (D1·D2·D4·D6·D9).
 */
export function OwnersPage() {
    const [status, setStatus] = useState<OwnerStatus | null>(null);
    const [qInput, setQInput] = useState("");
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const [result, setResult] = useState<OwnerListResult | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [registerOpen, setRegisterOpen] = useState(false);
    // 등록 대화상자가 닫힐 때마다 목록을 다시 불러오기 위한 트리거(값 자체는 의미 없음)
    const [reloadToken, setReloadToken] = useState(0);

    // 조회 조건이 바뀌면 렌더링 중에 바로 "불러오는 중"으로 바꾼다(useEffect 안에서 setState를 동기
    // 호출하면 리렌더링이 중첩돼 경고가 난다 — OwnerLayout의 서랍 닫힘 처리와 같은 방식).
    const requestKey = `${status ?? ""}|${q}|${page}|${reloadToken}`;
    const [appliedKey, setAppliedKey] = useState(requestKey);
    if (requestKey !== appliedKey) {
        setAppliedKey(requestKey);
        setLoading(true);
        setError(null);
    }

    useEffect(() => {
        let active = true;
        fetchOwners({ status: status ?? undefined, q: q || undefined, page })
            .then((data) => {
                if (active) {
                    setResult(data);
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setError(messageOf(err, "목록을 불러오지 못했어요"));
                }
            })
            .finally(() => {
                if (active) {
                    setLoading(false);
                }
            });
        return () => {
            active = false;
        };
    }, [status, q, page, reloadToken]);

    function handleStatusChange(next: OwnerStatus | null) {
        setStatus(next);
        setPage(0);
    }

    function handleSearchKeyDown(event: KeyboardEvent<HTMLInputElement>) {
        if (event.key === "Enter") {
            setQ(qInput.trim());
            setPage(0);
        }
    }

    const counts = result?.counts;
    const registerButton = (
        <Button
            variant="primary"
            size="medium"
            onClick={() => setRegisterOpen(true)}
        >
            사장님 등록
        </Button>
    );

    // 모바일 위쪽 바 오른쪽에 "등록" 버튼을 둔다(시안 AdminMobileOwners) — 본문에는 따로 두지 않는다
    // 버튼 JSX를 한 번만 만든다 — 매 렌더 새 객체면 위쪽 바 갱신이 무한 반복된다
    const registerAction = useMemo(
        () => (
            <button
                type="button"
                onClick={() => setRegisterOpen(true)}
                className="flex h-11 shrink-0 items-center justify-center rounded-md px-4 text-label font-bold text-primary"
            >
                등록
            </button>
        ),
        [],
    );
    useMobileTopBar({ action: registerAction });

    return (
        <>
            <PageHeader title="사장님 관리" actions={registerButton} />
            <PageBody>
                <div className="flex flex-col gap-3">
                    <div className="flex flex-col-reverse gap-3 md:flex-row md:items-center md:justify-between">
                        <div
                            role="radiogroup"
                            aria-label="상태"
                            className="scrollbar-none flex gap-2 overflow-x-auto"
                        >
                            {STATUS_FILTERS.map((filter) => (
                                <Chip
                                    key={filter.label}
                                    selected={status === filter.value}
                                    onSelect={() =>
                                        handleStatusChange(filter.value)
                                    }
                                >
                                    {filter.label}{" "}
                                    {counts && (
                                        <span className="font-medium opacity-80">
                                            {countFor(filter.value, counts)}
                                        </span>
                                    )}
                                </Chip>
                            ))}
                        </div>
                        <input
                            aria-label="이름·이메일 검색"
                            placeholder="이름 또는 이메일로 찾기"
                            value={qInput}
                            onChange={(event) => setQInput(event.target.value)}
                            onKeyDown={handleSearchKeyDown}
                            className={`${FIELD_CLASS} border-border-default md:w-70`}
                        />
                    </div>

                    {error && (
                        <p
                            role="alert"
                            className="text-body-sm text-danger-text"
                        >
                            {error}
                        </p>
                    )}
                    {loading && (
                        <SkeletonGroup
                            label="사장님 목록을 불러오는 중이에요"
                            className="flex flex-col gap-3"
                        >
                            {[0, 1, 2, 3, 4].map((row) => (
                                <div
                                    key={row}
                                    className="flex items-center gap-3 rounded-xl border border-border-default p-4"
                                >
                                    <Skeleton
                                        shape="circle"
                                        className="size-10"
                                    />
                                    <div className="flex min-w-0 flex-1 flex-col gap-2">
                                        <Skeleton className="h-4 w-1/3" />
                                        <Skeleton className="h-3 w-1/2" />
                                    </div>
                                    <Skeleton className="h-6 w-20 rounded-md" />
                                </div>
                            ))}
                        </SkeletonGroup>
                    )}
                    {!loading && result && result.items.length === 0 && (
                        <p className="text-body-sm text-text-secondary">
                            조건에 맞는 사장님이 없어요.
                        </p>
                    )}
                    {!loading && result && result.items.length > 0 && (
                        <>
                            <OwnersTable items={result.items} />
                            <OwnerCardList items={result.items} />
                        </>
                    )}
                    {result && result.totalPages > 1 && (
                        <div className="flex items-center justify-center gap-3 pt-2">
                            <Button
                                variant="outline"
                                size="medium"
                                disabled={page === 0}
                                onClick={() => setPage((p) => p - 1)}
                            >
                                이전
                            </Button>
                            <span className="text-caption text-text-tertiary tabular-nums">
                                {result.page + 1} / {result.totalPages}
                            </span>
                            <Button
                                variant="outline"
                                size="medium"
                                disabled={page >= result.totalPages - 1}
                                onClick={() => setPage((p) => p + 1)}
                            >
                                다음
                            </Button>
                        </div>
                    )}
                    <p className="text-caption text-text-tertiary">
                        이메일은 가려서 보여 줘요. 상세 화면에서 전체 주소를 볼
                        수 있어요. 한 페이지에 20명씩 보여 줘요.
                    </p>
                </div>
            </PageBody>
            <OwnerRegisterDialog
                open={registerOpen}
                onClose={() => setRegisterOpen(false)}
                onRegistered={() => setReloadToken((t) => t + 1)}
            />
        </>
    );
}
