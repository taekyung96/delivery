"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { ListState } from "@/components/common/ListState";
import { SectionCard } from "@/components/common/SectionCard";
import { Switch } from "@/components/common/Switch";
import { useToast } from "@/components/common/Toast";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { fetchSystemSettings } from "@/lib/api/adminQuery";
import { fetchMyOtp } from "@/lib/api/auth";
import { messageOf } from "@/lib/api/client";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { subjectParticle } from "@/lib/utils/koreanParticle";
import type { SystemSetting } from "@/types/adminQuery";
import { AdminOtpDialogs, type AdminOtpDialog } from "./AdminOtpDialogs";
import { NumberSettingDialog, type NumberSetting } from "./NumberSettingDialog";

/** 값을 눌러 바꾸는 숫자 설정. */
const IDLE_MINUTES: NumberSetting = {
    key: "ADMIN_IDLE_MINUTES",
    min: 10,
    max: 480,
    label: "시간 (분)",
    hint: "10분에서 480분까지 정할 수 있어요. 바꾸면 지금 로그인한 운영자에게도 바로 적용돼요.",
    savedMessage: "시간을 바꿨어요",
    failedMessage: "시간을 바꾸지 못했어요",
};
const MAIL_LIMIT: NumberSetting = {
    key: "MAIL_DAILY_LIMIT",
    min: 1,
    max: 2000,
    label: "하루에 보낼 수 있는 수 (1~2,000)",
    savedMessage: "한도를 바꿨어요",
    failedMessage: "한도를 바꾸지 못했어요",
};

/** "2026-12-22 17:20 · 김운영이 바꿈" */
function changedText(
    { updatedAt, updatedByName }: SystemSetting,
    verb = "바꿈",
): string {
    if (!updatedAt || !updatedByName) {
        return "처음 값 그대로예요";
    }
    return `${formatFullDateTime(updatedAt)} · ${updatedByName}${subjectParticle(updatedByName)} ${verb}`;
}

/** 설정 한 줄: 이름·설명·바꾼 사람과 오른쪽 조작. */
function SettingRow({
    setting,
    meta,
    children,
}: {
    setting: SystemSetting;
    meta: string;
    children: ReactNode;
}) {
    return (
        <div className="flex items-center gap-4 border-t border-bg-muted py-4">
            <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                <strong className="text-body text-text-primary">
                    {setting.settingName}
                </strong>
                <span className="text-body-sm text-text-secondary">
                    {setting.settingDescription}
                </span>
                <span className="text-caption text-text-tertiary">{meta}</span>
            </div>
            {children}
        </div>
    );
}

/** 숫자 설정 한 줄의 오른쪽: 현재 값과 "변경". */
function NumberValue({
    setting,
    unit,
    onEdit,
}: {
    setting: SystemSetting;
    unit: string;
    onEdit: () => void;
}) {
    return (
        <div className="flex shrink-0 flex-col items-end gap-2 md:flex-row md:items-center">
            <strong className="text-body whitespace-nowrap tabular-nums">
                {Number(setting.settingValue).toLocaleString("ko-KR")}
                {unit}
            </strong>
            <Button variant="outline" size="medium" onClick={onEdit}>
                변경
            </Button>
        </div>
    );
}

/** 운영자가 바꿀 수 있는 시스템 설정 화면. */
export function SettingsPage() {
    const menuName = useAdminMenuName("SETTING");
    const [editing, setEditing] = useState<NumberSetting | null>(null);
    const [otpDialog, setOtpDialog] = useState<AdminOtpDialog | null>(null);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    const { data, loading, error, reload } = useLoad(
        "settings",
        fetchSystemSettings,
        "설정을 불러오지 못했어요",
    );
    const mailLimit = data?.find(
        (setting) => setting.settingKey === MAIL_LIMIT.key,
    );
    const idleMinutes = data?.find(
        (setting) => setting.settingKey === IDLE_MINUTES.key,
    );
    const editingValue = data?.find(
        (setting) => setting.settingKey === editing?.key,
    );
    const adminOtp = data?.find(
        (setting) => setting.settingKey === "ADMIN_OTP_ENABLED",
    );
    const otpOn = adminOtp?.settingValue === "Y";

    /** 켤 때는 내 인증 앱이 연결돼 있는지에 따라 다른 창을 연다 (T3). */
    async function handleOtpSwitch(next: boolean) {
        if (!next) {
            setOtpDialog("turnOff");
            return;
        }
        try {
            const status = await run(fetchMyOtp);
            if (status) {
                setOtpDialog(status.registered ? "turnOn" : "connect");
            }
        } catch (e) {
            showToast({
                variant: "error",
                message: messageOf(e, "인증 앱 연결 여부를 확인하지 못했어요"),
            });
        }
    }

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListState
                        error={error}
                        // 저장 뒤 다시 불러올 때는 화면을 그대로 둔다
                        loading={loading && !data}
                        loadingLabel="설정을 불러오는 중이에요"
                        empty={!mailLimit && !adminOtp && !idleMinutes}
                        emptyText="바꿀 수 있는 설정이 없어요."
                    >
                        {(adminOtp || idleMinutes) && (
                            <SectionCard title="보안" className="max-md:p-4">
                                {adminOtp && (
                                    <SettingRow
                                        setting={adminOtp}
                                        meta={changedText(
                                            adminOtp,
                                            otpOn ? "켬" : "끔",
                                        )}
                                    >
                                        <div className="flex shrink-0 items-center gap-2">
                                            <span className="text-caption text-text-tertiary">
                                                {otpOn ? "켜짐" : "꺼짐"}
                                            </span>
                                            <Switch
                                                checked={otpOn}
                                                onChange={handleOtpSwitch}
                                                label={adminOtp.settingName}
                                                disabled={pending}
                                            />
                                        </div>
                                    </SettingRow>
                                )}
                                {idleMinutes && (
                                    <SettingRow
                                        setting={idleMinutes}
                                        meta={changedText(idleMinutes)}
                                    >
                                        <NumberValue
                                            setting={idleMinutes}
                                            unit="분"
                                            onEdit={() =>
                                                setEditing(IDLE_MINUTES)
                                            }
                                        />
                                    </SettingRow>
                                )}
                            </SectionCard>
                        )}
                        {mailLimit && (
                            <SectionCard title="메일" className="max-md:p-4">
                                <SettingRow
                                    setting={mailLimit}
                                    meta={changedText(mailLimit)}
                                >
                                    <NumberValue
                                        setting={mailLimit}
                                        unit="통"
                                        onEdit={() => setEditing(MAIL_LIMIT)}
                                    />
                                </SettingRow>
                            </SectionCard>
                        )}
                        <p className="text-caption text-text-tertiary">
                            비밀번호나 키 같은 비밀값은 여기에 두지 않아요. 바꾼
                            내용은 작업 기록에 남아요.
                        </p>
                    </ListState>
                </div>
            </PageBody>
            {editing && editingValue && (
                <NumberSettingDialog
                    setting={editing}
                    title={editingValue.settingName}
                    value={editingValue.settingValue}
                    onClose={() => setEditing(null)}
                    onSaved={() => {
                        setEditing(null);
                        reload();
                    }}
                />
            )}
            {otpDialog && (
                <AdminOtpDialogs
                    dialog={otpDialog}
                    onClose={() => setOtpDialog(null)}
                    onChanged={() => {
                        setOtpDialog(null);
                        reload();
                    }}
                />
            )}
        </>
    );
}
