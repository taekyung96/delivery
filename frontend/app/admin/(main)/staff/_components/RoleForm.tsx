"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { Button, LINK_BUTTON_CLASS } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { Dialog } from "@/components/common/Dialog";
import { LockIcon } from "@/components/common/LockIcon";
import { SelectField } from "@/components/common/SelectField";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { deleteAdminRole, saveAdminRole } from "@/lib/api/adminStaff";
import { messageOf } from "@/lib/api/client";
import type { AdminRole, AdminRoleList } from "@/types/adminStaff";

interface RoleFormProps {
    data: AdminRoleList;
    /** null이면 새 권한. */
    role: AdminRole | null;
    /** 모바일 전체 화면 안에 그린다. */
    mobile: boolean;
    onCancel: () => void;
    onSaved: (roleId: number) => void;
    onDeleted: () => void;
}

/** 권한 1개의 이름·레벨·메뉴 편집. 고칠 수 없는 권한은 읽기만 한다. */
export function RoleForm({
    data,
    role,
    mobile,
    onCancel,
    onSaved,
    onDeleted,
}: RoleFormProps) {
    const editable = role ? role.editable : true;
    const [name, setName] = useState(role?.roleName ?? "");
    const [level, setLevel] = useState(role?.level ?? data.levels.at(-1) ?? 5);
    const [checked, setChecked] = useState(() => new Set(role?.menuCodes));
    const [error, setError] = useState<string | null>(null);
    const [deleting, setDeleting] = useState(false);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    const levels = data.levels.includes(level)
        ? data.levels
        : [level, ...data.levels];

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        if (!name.trim() || checked.size === 0) {
            setError("권한 이름을 입력하고 메뉴를 하나 이상 골라 주세요");
            return;
        }
        setError(null);
        try {
            await run(async () => {
                const roleId = await saveAdminRole(role?.roleId ?? null, {
                    roleName: name.trim(),
                    level,
                    menuCodes: [...checked],
                });
                showToast({ variant: "success", message: "저장했어요" });
                onSaved(roleId);
            });
        } catch (err) {
            setError(messageOf(err, "저장하지 못했어요"));
        }
    }

    const deleteButton = role && editable && (
        <Button
            variant="dangerOutline"
            size="medium"
            disabled={pending}
            onClick={() => setDeleting(true)}
        >
            권한 삭제
        </Button>
    );

    const content = (
        <form
            onSubmit={handleSubmit}
            noValidate
            className={
                mobile
                    ? "flex min-h-0 flex-1 flex-col"
                    : "flex flex-col rounded-xl border border-border-default"
            }
        >
            <div
                className={`flex flex-col gap-4 p-4 ${mobile ? "min-h-0 flex-1 overflow-y-auto" : ""}`}
            >
                <div className="flex gap-3">
                    <div className="min-w-0 flex-1">
                        <TextField
                            label="권한 이름"
                            value={name}
                            onChange={(event) => setName(event.target.value)}
                            maxLength={20}
                            disabled={!editable}
                        />
                    </div>
                    <div className="w-28 lg:w-48">
                        <SelectField
                            label="레벨"
                            value={level}
                            disabled={!editable}
                            onChange={(event) =>
                                setLevel(Number(event.target.value))
                            }
                        >
                            {levels.map((value) => (
                                <option key={value} value={value}>
                                    {value}
                                </option>
                            ))}
                        </SelectField>
                    </div>
                </div>
                <p className="text-caption break-keep text-text-tertiary">
                    숫자가 작을수록 높아요. 운영자는 자기 권한과 더 낮은 레벨만
                    볼 수 있어요.
                </p>
                <div className="flex flex-col gap-1">
                    <h2 className="text-subheading font-bold text-text-primary">
                        쓸 수 있는 메뉴
                    </h2>
                    <p className="text-caption break-keep text-text-tertiary">
                        {role?.master
                            ? "마스터는 모든 메뉴를 쓰고, 고치거나 지울 수 없어요."
                            : "체크한 메뉴만 왼쪽에 보이고, 주소로 직접 들어가도 막혀요."}
                    </p>
                </div>
                {data.menuGroups.map((group) => (
                    <fieldset key={group.groupName} className="flex flex-col">
                        <legend className="pb-1 text-caption font-bold text-text-tertiary">
                            {group.groupName}
                        </legend>
                        {group.menus.map((menu) => (
                            <label
                                key={menu.menuCode}
                                className="flex min-h-11 items-center gap-3 py-0.5"
                            >
                                {menu.masterOnly && !role?.master ? (
                                    <span className="flex size-5 shrink-0 items-center justify-center text-text-tertiary">
                                        <LockIcon />
                                    </span>
                                ) : (
                                    <input
                                        type="checkbox"
                                        className="size-5 shrink-0 accent-primary"
                                        checked={
                                            role?.master ||
                                            checked.has(menu.menuCode)
                                        }
                                        disabled={!editable || !menu.grantable}
                                        onChange={(event) => {
                                            const next = new Set(checked);
                                            if (event.target.checked) {
                                                next.add(menu.menuCode);
                                            } else {
                                                next.delete(menu.menuCode);
                                            }
                                            setChecked(next);
                                        }}
                                    />
                                )}
                                <span className="flex min-w-0 flex-1 flex-col">
                                    <span className="text-body-sm font-medium text-text-primary">
                                        {menu.menuName}
                                    </span>
                                    <span className="text-caption break-keep text-text-tertiary">
                                        {menu.description}
                                    </span>
                                </span>
                                {menu.masterOnly && (
                                    <span className="shrink-0 text-caption text-text-tertiary">
                                        마스터만
                                    </span>
                                )}
                            </label>
                        ))}
                    </fieldset>
                ))}
                {error && (
                    <p role="alert" className="text-caption text-danger-text">
                        {error}
                    </p>
                )}
            </div>
            {editable && (
                <div className="flex justify-between gap-2 border-t border-bg-muted p-4">
                    {!mobile && <div>{deleteButton}</div>}
                    <div className={`flex gap-2 ${mobile ? "w-full" : ""}`}>
                        {!mobile && (
                            <Button
                                variant="secondary"
                                size="medium"
                                onClick={onCancel}
                                disabled={pending}
                            >
                                취소
                            </Button>
                        )}
                        <Button
                            type="submit"
                            size="medium"
                            className={mobile ? "flex-1" : ""}
                            loading={pending}
                        >
                            저장
                        </Button>
                    </div>
                </div>
            )}
            {deleting && role && role.userCount > 0 && (
                <Dialog
                    open
                    onClose={() => setDeleting(false)}
                    title="이 권한은 지금 지울 수 없어요"
                >
                    <p className="text-body-sm break-keep text-text-secondary">
                        {role.roleName} 권한을 쓰는 운영자가 {role.userCount}명
                        있어요. 다른 권한으로 바꾼 뒤에 지워 주세요.
                    </p>
                    <div className="flex justify-end gap-2">
                        <Button
                            variant="secondary"
                            size="medium"
                            onClick={() => setDeleting(false)}
                        >
                            닫기
                        </Button>
                        <Link
                            href={`/admin/staff?tab=staff&roleId=${role.roleId}`}
                            className={LINK_BUTTON_CLASS}
                        >
                            운영자 보기
                        </Link>
                    </div>
                </Dialog>
            )}
            {deleting && role && role.userCount === 0 && (
                <ConfirmDialog
                    open
                    onClose={() => setDeleting(false)}
                    title="권한을 삭제할까요?"
                    confirmLabel="삭제"
                    errorMessage="삭제하지 못했어요"
                    onConfirm={async () => {
                        await deleteAdminRole(role.roleId);
                        showToast({
                            variant: "success",
                            message: "권한을 삭제했어요",
                        });
                        onDeleted();
                    }}
                >
                    <p className="text-body-sm text-text-secondary">
                        {role.roleName} 권한을 지워요. 되돌릴 수 없어요.
                    </p>
                </ConfirmDialog>
            )}
        </form>
    );

    if (!mobile) {
        return content;
    }
    return (
        <Dialog
            open
            onClose={onCancel}
            closeDisabled={pending}
            title={role ? "권한 수정" : "권한 만들기"}
            mobileScreen={{
                action: role && editable && (
                    <button
                        type="button"
                        onClick={() => setDeleting(true)}
                        disabled={pending}
                        className="flex h-11 items-center px-3 text-label font-bold text-danger-text"
                    >
                        삭제
                    </button>
                ),
            }}
        >
            {content}
        </Dialog>
    );
}
