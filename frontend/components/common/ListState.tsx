import type { ReactNode } from "react";
import { ListSkeleton } from "@/components/common/ListSkeleton";

/** 목록의 오류·불러오는 중·빈 상태를 그리고, 항목이 있으면 children을 보여준다. */
export function ListState({
    error,
    loading,
    loadingLabel,
    empty,
    emptyText,
    children,
}: {
    error: string | null;
    loading: boolean;
    loadingLabel: string;
    empty: boolean;
    emptyText: string;
    children: ReactNode;
}) {
    if (error) {
        return (
            <p role="alert" className="text-body-sm text-danger-text">
                {error}
            </p>
        );
    }
    if (loading) {
        return <ListSkeleton label={loadingLabel} />;
    }
    if (empty) {
        return <p className="text-body-sm text-text-secondary">{emptyText}</p>;
    }
    return children;
}
