"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { ListState } from "@/components/common/ListState";
import { SearchField } from "@/components/common/SearchField";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchCodeGroups } from "@/lib/api/code";
import type { CodeGroup } from "@/types/code";
import { CodeItems } from "./CodeItems";

/** 오른쪽 영역에 항목 대신 보여 주는 안내 상자. */
function Placeholder({ children }: { children: ReactNode }) {
    return (
        <div className="flex min-h-80 flex-col items-center justify-center gap-2 rounded-xl border border-border-default p-5 text-center">
            {children}
        </div>
    );
}

const CARD_CLASS = "flex-col gap-1 rounded-xl border p-4";

function GroupText({ group }: { group: CodeGroup }) {
    return (
        <>
            <span className="text-body-sm font-bold text-text-primary">
                {group.groupName}
            </span>
            <span className="text-caption break-all text-text-tertiary">
                {group.groupCode} · {group.count}개
            </span>
        </>
    );
}

/**
 * 공통 코드 (시안 AdminCodes·AdminCodesSearchEmpty·AdminMobileCodes). 태블릿·PC는 왼쪽 묶음 + 오른쪽 항목,
 * 모바일은 묶음 목록만 보이고 누르면 항목 화면으로 간다. 오른쪽에는 왼쪽 목록에 보이는 묶음만 연다.
 */
export function CodesPage() {
    const menuName = useAdminMenuName("CODE");
    const param = useSearchParams().get("group");
    const { data, error, reload } = useLoad(
        "code-groups",
        fetchCodeGroups,
        "공통 코드를 불러오지 못했어요",
    );
    const [keyword, setKeyword] = useState("");
    // 검색어를 지우면 입력칸도 비워야 해서 새로 만든다
    const [searchKey, setSearchKey] = useState(0);
    const [adding, setAdding] = useState(false);

    const groups = data ?? [];
    const needle = keyword.toLowerCase();
    const visible = groups.filter(
        (group) =>
            group.groupName.toLowerCase().includes(needle) ||
            group.groupCode.toLowerCase().includes(needle),
    );
    const selectedCode = param ?? groups[0]?.groupCode;
    const selected = visible.find((group) => group.groupCode === selectedCode);

    function clearSearch() {
        setKeyword("");
        setSearchKey((key) => key + 1);
    }

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <ListState
                    error={data ? null : error}
                    loading={!data}
                    loadingLabel="공통 코드를 불러오는 중이에요"
                    empty={false}
                    emptyText=""
                >
                    <div className="flex flex-col gap-4 md:flex-row md:items-start">
                        <div className="flex flex-col gap-2 md:sticky md:top-0 md:max-h-screen md:w-60 md:shrink-0 lg:w-78">
                            <SearchField
                                key={searchKey}
                                label="그룹 검색"
                                placeholder="그룹 이름·코드로 찾기"
                                onSearch={setKeyword}
                                widthClass="md:w-full"
                            />
                            {visible.length === 0 ? (
                                <p className="py-6 text-center text-body-sm text-text-tertiary">
                                    찾는 그룹이 없어요
                                </p>
                            ) : (
                                <ul className="flex min-h-0 flex-col gap-2 overflow-y-auto">
                                    {visible.map((group) => (
                                        <li key={group.groupCode}>
                                            <Link
                                                href={`/admin/codes/${group.groupCode}`}
                                                className={`flex md:hidden ${CARD_CLASS} border-border-default`}
                                            >
                                                <GroupText group={group} />
                                            </Link>
                                            <Link
                                                href={`/admin/codes?group=${group.groupCode}`}
                                                replace
                                                scroll={false}
                                                aria-current={
                                                    group === selected
                                                        ? "true"
                                                        : undefined
                                                }
                                                className={`hidden md:flex ${CARD_CLASS} ${
                                                    group === selected
                                                        ? "border-primary bg-primary-surface ring-1 ring-primary ring-inset"
                                                        : "border-border-default"
                                                }`}
                                            >
                                                <GroupText group={group} />
                                            </Link>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </div>
                        <div className="hidden min-w-0 flex-1 md:block">
                            {selected ? (
                                <CodeItems
                                    key={selected.groupCode}
                                    group={selected}
                                    showHeader
                                    adding={adding}
                                    onAddingChange={setAdding}
                                    onCreated={reload}
                                />
                            ) : visible.length === 0 ? (
                                <Placeholder>
                                    <p className="text-subheading font-bold text-text-primary">
                                        보여 줄 그룹이 없어요
                                    </p>
                                    <p className="text-body-sm text-text-tertiary">
                                        그룹 이름이나 코드를 다시 확인해 주세요.
                                    </p>
                                    <Button
                                        variant="outline"
                                        size="medium"
                                        className="mt-2"
                                        onClick={clearSearch}
                                    >
                                        검색어 지우기
                                    </Button>
                                </Placeholder>
                            ) : (
                                <Placeholder>
                                    <p className="text-body-sm text-text-tertiary">
                                        왼쪽에서 그룹을 골라 주세요
                                    </p>
                                </Placeholder>
                            )}
                        </div>
                    </div>
                </ListState>
            </PageBody>
        </>
    );
}
