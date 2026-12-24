"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { Dialog } from "@/components/common/Dialog";
import { InfoList } from "@/components/common/InfoList";
import { SelectField } from "@/components/common/SelectField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import {
    changeAdminStaffRole,
    reissueAdminSetupLink,
    setAdminStaffSuspended,
} from "@/lib/api/adminStaff";
import { messageOf } from "@/lib/api/client";
import { lastLoginText } from "@/lib/utils/lastLoginText";
import type { AdminRole, AdminStaff } from "@/types/adminStaff";
import { otpText, STAFF_STATUS_LABEL } from "./staffText";

/** 운영자 상세. 바꿀 수 없는 대상(나·같은 권한)은 정보와 닫기만 보인다. */
export function StaffDetailDialog({
    staff,
    roles,
    onClose,
    onChanged,
}: {
    staff: AdminStaff;
    roles: AdminRole[];
    onClose: () => void;
    onChanged: () => void;
}) {
    const [roleId, setRoleId] = useState(staff.roleId);
    const [confirming, setConfirming] = useState(false);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function act(request: () => Promise<string>, failMessage: string) {
        try {
            await run(async () => {
                const message = await request();
                showToast({ variant: "success", message });
                onChanged();
                onClose();
            });
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, failMessage),
            });
        }
    }

    function statusButton() {
        if (staff.status === "PENDING") {
            return (
                <Button
                    variant="outline"
                    size="medium"
                    disabled={pending}
                    onClick={() =>
                        act(async () => {
                            const result = await reissueAdminSetupLink(
                                staff.userId,
                            );
                            if (!result.mailSent) {
                                throw new Error("mail");
                            }
                            return "설정 링크를 다시 보냈어요";
                        }, "메일을 보내지 못했어요")
                    }
                >
                    설정 링크 다시 보내기
                </Button>
            );
        }
        if (staff.status === "SUSPENDED") {
            return (
                <Button
                    variant="outline"
                    size="medium"
                    disabled={pending}
                    onClick={() =>
                        act(async () => {
                            await setAdminStaffSuspended(staff.userId, false);
                            return "정지를 해제했어요";
                        }, "정지를 해제하지 못했어요")
                    }
                >
                    정지 해제
                </Button>
            );
        }
        return (
            <Button
                variant="dangerOutline"
                size="medium"
                disabled={pending}
                onClick={() => setConfirming(true)}
            >
                계정 정지
            </Button>
        );
    }

    if (confirming) {
        return (
            <ConfirmDialog
                open
                onClose={() => setConfirming(false)}
                title="계정을 정지할까요?"
                confirmLabel="정지"
                errorMessage="정지하지 못했어요"
                onConfirm={async () => {
                    await setAdminStaffSuspended(staff.userId, true);
                    showToast({
                        variant: "success",
                        message: "계정을 정지했어요",
                    });
                    onChanged();
                    onClose();
                }}
            >
                <p className="text-body-sm text-text-secondary">
                    {staff.userName} 운영자는 바로 로그아웃되고 다시 로그인할 수
                    없어요.
                </p>
            </ConfirmDialog>
        );
    }

    const note = {
        ACTIVE: null,
        PENDING:
            "아직 비밀번호를 정하지 않았어요. 링크를 다시 보내면 이전 링크는 쓸 수 없어요.",
        SUSPENDED: "정지된 계정은 로그인할 수 없어요.",
    }[staff.status];

    return (
        <Dialog
            open
            onClose={onClose}
            closeDisabled={pending}
            title={staff.userName}
        >
            <InfoList
                rows={[
                    ["이메일", staff.email],
                    ...(staff.editable
                        ? []
                        : [["권한", staff.roleName] as [string, string]]),
                    ["상태", STAFF_STATUS_LABEL[staff.status]],
                    ["인증 앱", otpText(staff)],
                    ["마지막 로그인", lastLoginText(staff.lastLoginAt)],
                ]}
            />
            {staff.editable && (
                <>
                    <SelectField
                        label="권한"
                        value={roleId}
                        onChange={(event) =>
                            setRoleId(Number(event.target.value))
                        }
                    >
                        {roles
                            .filter(
                                (role) =>
                                    role.assignable ||
                                    role.roleId === staff.roleId,
                            )
                            .map((role) => (
                                <option key={role.roleId} value={role.roleId}>
                                    {role.roleName}
                                </option>
                            ))}
                    </SelectField>
                    <p className="text-caption text-text-tertiary">
                        권한을 바꾸면 다시 로그인하지 않아도 바로 적용돼요.
                    </p>
                    {note && (
                        <p className="rounded-md bg-primary-surface px-4 py-3 text-label break-keep text-text-secondary">
                            {note}
                        </p>
                    )}
                </>
            )}
            <div className="mt-1 flex flex-wrap items-center gap-2">
                {staff.editable && statusButton()}
                <div className="ml-auto flex gap-2">
                    <Button
                        variant="secondary"
                        size="medium"
                        onClick={onClose}
                        disabled={pending}
                    >
                        닫기
                    </Button>
                    {staff.editable && (
                        <Button
                            size="medium"
                            loading={pending}
                            disabled={roleId === staff.roleId}
                            onClick={() =>
                                act(async () => {
                                    await changeAdminStaffRole(
                                        staff.userId,
                                        roleId,
                                    );
                                    return "권한을 바꿨어요";
                                }, "권한을 바꾸지 못했어요")
                            }
                        >
                            저장
                        </Button>
                    )}
                </div>
            </div>
        </Dialog>
    );
}
