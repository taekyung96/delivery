"use client";

import { useState } from "react";
import { DetailState } from "@/components/common/DetailState";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminNotice } from "@/lib/api/notice";
import { NoticeForm } from "./NoticeForm";

/** 새 공지 화면. */
export function NewNoticePage() {
    // 화면을 떠나도 상태가 남는다(Activity). 저장을 마치면 key를 바꿔 다음 작성을 빈 폼으로 시작한다
    const [formKey, setFormKey] = useState(0);
    return (
        <NoticeForm
            key={formKey}
            notice={null}
            onSaved={() => setFormKey((key) => key + 1)}
        />
    );
}

/** 공지 수정 화면. 불러올 때마다 받은 값으로 폼을 새로 만든다. */
export function NoticeEditPage({ noticeId }: { noticeId: number }) {
    const { data, loadCount, error, reload } = useLoad(
        String(noticeId),
        () => fetchAdminNotice(noticeId),
        "공지를 불러오지 못했어요",
    );

    if (!data || error) {
        return (
            <>
                <PageHeader
                    title="공지 수정"
                    back={{ href: "/admin/notices", label: "목록으로" }}
                />
                <DetailState
                    error={error}
                    errorTitle="공지를 불러오지 못했어요"
                    onRetry={reload}
                />
            </>
        );
    }
    return <NoticeForm key={loadCount} notice={data} onReload={reload} />;
}
