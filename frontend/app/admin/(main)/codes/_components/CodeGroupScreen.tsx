"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { useMemo, useState } from "react";
import { ListState } from "@/components/common/ListState";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useDesktopRedirect } from "@/hooks/useDesktopRedirect";
import { useLoad } from "@/hooks/useLoad";
import { fetchCodeGroups } from "@/lib/api/code";
import { CodeItems } from "./CodeItems";

/**
 * 모바일의 코드 항목 화면 (시안 AdminMobileCodeItems). 추가 버튼은 위쪽 바에 둔다.
 * 768px 이상이면 "/admin/codes"의 오른쪽 영역으로 보낸다.
 */
export function CodeGroupScreen({ groupCode }: { groupCode: string }) {
    const menuName = useAdminMenuName("CODE");
    useDesktopRedirect(`/admin/codes?group=${encodeURIComponent(groupCode)}`);
    const { data, error } = useLoad(
        "code-groups",
        fetchCodeGroups,
        "공통 코드를 불러오지 못했어요",
    );
    const group = data?.find((item) => item.groupCode === groupCode);
    const [adding, setAdding] = useState(false);
    const action = useMemo(
        () => (
            <button
                type="button"
                onClick={() => setAdding(true)}
                className="min-h-11 px-2 text-body-sm font-bold text-primary"
            >
                추가
            </button>
        ),
        [],
    );
    useMobileTopBar({
        title: group?.groupName,
        backHref: "/admin/codes",
        action: group ? action : undefined,
    });

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <ListState
                    error={data ? null : error}
                    loading={!data}
                    loadingLabel="공통 코드를 불러오는 중이에요"
                    empty={!group}
                    emptyText="찾는 그룹이 없어요"
                >
                    {group && (
                        <CodeItems
                            group={group}
                            adding={adding}
                            onAddingChange={setAdding}
                        />
                    )}
                </ListState>
            </PageBody>
        </>
    );
}
