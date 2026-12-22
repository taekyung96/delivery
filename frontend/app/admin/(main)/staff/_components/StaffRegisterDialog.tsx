"use client";

import { useState } from "react";
import { InviteDialog } from "@/components/common/InviteDialog";
import { SelectField } from "@/components/common/SelectField";
import {
    registerAdminStaff,
    reissueAdminSetupLink,
} from "@/lib/api/adminStaff";
import type { AdminRoleList } from "@/types/adminStaff";

/** 운영자 등록 대화상자. 내가 줄 수 있는 권한만 고른다. */
export function StaffRegisterDialog({
    data,
    onClose,
    onRegistered,
}: {
    data: AdminRoleList | null;
    onClose: () => void;
    onRegistered: () => void;
}) {
    const [roleId, setRoleId] = useState<number | null>(null);
    const roles = data?.roles.filter((role) => role.assignable) ?? [];
    const role = roles.find((r) => r.roleId === roleId);
    const menuNames = data?.menuGroups
        .flatMap((group) => group.menus)
        .filter(
            (menu) => role?.master || role?.menuCodes.includes(menu.menuCode),
        )
        .map((menu) => menu.menuName);

    return (
        <InviteDialog
            open
            nameFirst
            onClose={onClose}
            onRegistered={onRegistered}
            title="운영자 등록"
            doneTitle="운영자를 등록했어요"
            notice="비밀번호를 정하는 링크를 메일로 보내요. 링크는 1시간 동안 쓸 수 있어요."
            sentText="비밀번호 설정 메일을 보냈어요. 1시간 안에 링크로 비밀번호를 정하면 로그인할 수 있어요."
            validate={(userName, email) =>
                userName && email && role
                    ? null
                    : "이름, 이메일, 권한을 모두 입력해 주세요"
            }
            register={(userName, email) =>
                registerAdminStaff({ userName, email, roleId: roleId! })
            }
            resend={reissueAdminSetupLink}
        >
            <SelectField
                label="권한"
                value={roleId ?? ""}
                onChange={(event) =>
                    setRoleId(Number(event.target.value) || null)
                }
            >
                <option value="">권한을 골라 주세요</option>
                {roles.map((r) => (
                    <option key={r.roleId} value={r.roleId}>
                        {r.roleName}
                    </option>
                ))}
            </SelectField>
            {role && (
                <p className="text-caption break-keep text-text-tertiary">
                    쓸 수 있는 메뉴: {menuNames?.join(", ")}
                </p>
            )}
        </InviteDialog>
    );
}
