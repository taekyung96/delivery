"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { ListState } from "@/components/common/ListState";
import { SectionCard } from "@/components/common/SectionCard";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchSystemSettings } from "@/lib/api/adminQuery";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { subjectParticle } from "@/lib/utils/koreanParticle";
import type { SystemSetting } from "@/types/adminQuery";
import { MailLimitDialog } from "./MailLimitDialog";

/** "2026-12-22 17:20 · 김운영이 바꿈" */
function changedText({ updatedAt, updatedByName }: SystemSetting): string {
    if (!updatedAt || !updatedByName) {
        return "처음 값 그대로예요";
    }
    return `${formatFullDateTime(updatedAt)} · ${updatedByName}${subjectParticle(updatedByName)} 바꿈`;
}

/** 운영자가 바꿀 수 있는 시스템 설정 화면. */
export function SettingsPage() {
    const [editing, setEditing] = useState(false);
    const { data, loading, error, reload } = useLoad(
        "settings",
        fetchSystemSettings,
        "설정을 불러오지 못했어요",
    );
    const mailLimit = data?.find(
        (setting) => setting.settingKey === "MAIL_DAILY_LIMIT",
    );

    return (
        <>
            <PageHeader title="시스템 설정" />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListState
                        error={error}
                        // 저장 뒤 다시 불러올 때는 화면을 그대로 둔다
                        loading={loading && !data}
                        loadingLabel="설정을 불러오는 중이에요"
                        empty={!mailLimit}
                        emptyText="바꿀 수 있는 설정이 없어요."
                    >
                        {mailLimit && (
                            <SectionCard title="메일" className="max-md:p-4">
                                <div className="flex items-center gap-4 border-t border-bg-muted py-4">
                                    <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                                        <strong className="text-body text-text-primary">
                                            {mailLimit.settingName}
                                        </strong>
                                        <span className="text-body-sm text-text-secondary">
                                            {mailLimit.settingDescription}
                                        </span>
                                        <span className="text-caption text-text-tertiary">
                                            {changedText(mailLimit)}
                                        </span>
                                    </div>
                                    <div className="flex shrink-0 flex-col items-end gap-2 md:flex-row md:items-center">
                                        <strong className="text-body whitespace-nowrap tabular-nums">
                                            {Number(
                                                mailLimit.settingValue,
                                            ).toLocaleString("ko-KR")}
                                            통
                                        </strong>
                                        <Button
                                            variant="outline"
                                            size="medium"
                                            onClick={() => setEditing(true)}
                                        >
                                            변경
                                        </Button>
                                    </div>
                                </div>
                            </SectionCard>
                        )}
                        <p className="text-caption text-text-tertiary">
                            비밀번호나 키 같은 비밀값은 여기에 두지 않아요. 바꾼
                            내용은 작업 기록에 남아요.
                        </p>
                    </ListState>
                </div>
            </PageBody>
            {editing && mailLimit && (
                <MailLimitDialog
                    title={mailLimit.settingName}
                    value={mailLimit.settingValue}
                    onClose={() => setEditing(false)}
                    onSaved={() => {
                        setEditing(false);
                        reload();
                    }}
                />
            )}
        </>
    );
}
