"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { useMemo, useState } from "react";
import { Button } from "@/components/common/Button";
import { FilterChips } from "@/components/common/FilterChips";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { Pagination } from "@/components/common/Pagination";
import { SearchField } from "@/components/common/SearchField";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchOwners } from "@/lib/api/adminOwner";
import type {
    OwnerListResult,
    OwnerStatus,
    OwnerStatusCounts,
} from "@/types/adminOwner";
import { OwnerCardList } from "./OwnerCardList";
import { OwnerRegisterDialog } from "./OwnerRegisterDialog";
import { OwnersTable } from "./OwnersTable";

/** 상태 필터 칩 순서·라벨. value가 null이면 "전체"(상태 파라미터 없이 호출). */
const STATUS_FILTERS: {
    value: OwnerStatus | null;
    label: string;
    countKey: keyof OwnerStatusCounts;
}[] = [
    { value: null, label: "전체", countKey: "all" },
    { value: "ACTIVE", label: "사용 중", countKey: "active" },
    { value: "PENDING", label: "비밀번호 설정 전", countKey: "pending" },
    { value: "SUSPENDED", label: "정지", countKey: "suspended" },
];

/**
 * 사장님 관리 화면 본문. "/admin/owners" 경로. 상태 필터·검색·표(태블릿·PC)/카드(모바일)·페이지,
 * 등록 대화상자를 다룬다 (D1·D2·D4·D6·D9).
 */
export function OwnersPage() {
    const menuName = useAdminMenuName("OWNER");
    const [status, setStatus] = useState<OwnerStatus | null>(null);
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const [registerOpen, setRegisterOpen] = useState(false);
    const {
        data: result,
        loading,
        error,
        reload,
    } = useLoad<OwnerListResult>(
        `${status ?? ""}|${q}|${page}`,
        () =>
            fetchOwners({
                status: status ?? undefined,
                q: q || undefined,
                page,
            }),
        "목록을 불러오지 못했어요",
    );

    function handleStatusChange(next: OwnerStatus | null) {
        setStatus(next);
        setPage(0);
    }

    function handleSearch(keyword: string) {
        setQ(keyword);
        setPage(0);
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
            <PageHeader title={menuName} actions={registerButton} />
            <PageBody>
                <div className="flex flex-col gap-3">
                    <div className="flex flex-col-reverse gap-3 md:flex-row md:items-center md:justify-between">
                        <FilterChips
                            label="상태"
                            options={STATUS_FILTERS.map((filter) => ({
                                value: filter.value,
                                label: filter.label,
                                count: counts?.[filter.countKey],
                            }))}
                            value={status}
                            onChange={handleStatusChange}
                        />
                        <SearchField
                            label="이름·이메일 검색"
                            placeholder="이름 또는 이메일로 찾기"
                            onSearch={handleSearch}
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
                        <ListSkeleton label="사장님 목록을 불러오는 중이에요" />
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
                    {result && (
                        <Pagination
                            page={page}
                            totalPages={result.totalPages}
                            onChange={setPage}
                        />
                    )}
                    <p className="text-caption text-text-tertiary">
                        이메일은 가려서 보여 줘요. 상세 화면에서 전체 주소를 볼
                        수 있어요. 한 페이지에 20명씩 보여 줘요.
                    </p>
                </div>
            </PageBody>
            {registerOpen && (
                <OwnerRegisterDialog
                    onClose={() => setRegisterOpen(false)}
                    onRegistered={reload}
                />
            )}
        </>
    );
}
