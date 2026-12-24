"use client";

import { useCallback, useState } from "react";
import { Badge } from "@/components/common/Badge";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { Pagination } from "@/components/common/Pagination";
import { SearchField } from "@/components/common/SearchField";
import { SelectField } from "@/components/common/SelectField";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminRoles, fetchAdminStaff } from "@/lib/api/adminStaff";
import { lastLoginText } from "@/lib/utils/lastLoginText";
import type { OwnerStatus, OwnerStatusCounts } from "@/types/adminOwner";
import type { AdminRole, AdminStaff } from "@/types/adminStaff";
import { StaffDetailDialog } from "./StaffDetailDialog";
import { StaffFrame } from "./StaffFrame";
import { StaffRegisterDialog } from "./StaffRegisterDialog";
import { otpText, STAFF_STATUS_LABEL } from "./staffText";

const STATUS_TEXT_CLASS: Record<OwnerStatus, string> = {
    ACTIVE: "text-text-primary",
    PENDING: "text-text-tertiary",
    SUSPENDED: "text-danger-text",
};

const STATUS_FILTERS: {
    value: OwnerStatus | null;
    label: string;
    countKey: keyof OwnerStatusCounts;
}[] = [
    { value: null, label: "전체", countKey: "all" },
    { value: "ACTIVE", label: "이용 중", countKey: "active" },
    { value: "PENDING", label: "초대함", countKey: "pending" },
    { value: "SUSPENDED", label: "정지", countKey: "suspended" },
];

/** 마스터 권한은 파란 배지로 구분한다. */
function RoleBadge({ name, roles }: { name: string; roles: AdminRole[] }) {
    const master = roles.some((role) => role.master && role.roleName === name);
    return <Badge variant={master ? "primary" : "neutral"}>{name}</Badge>;
}

/** 운영자 목록. 상태·권한·이름으로 좁히고, 눌러서 상세를 연다. */
export function StaffTab({ initialRoleId }: { initialRoleId: number | null }) {
    const [status, setStatus] = useState<OwnerStatus | null>(null);
    const [roleId, setRoleId] = useState(initialRoleId);
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const [registering, setRegistering] = useState(false);
    const [selected, setSelected] = useState<AdminStaff | null>(null);
    const openRegister = useCallback(() => setRegistering(true), []);
    const roleList = useLoad(
        "roles",
        fetchAdminRoles,
        "권한을 불러오지 못했어요",
    );
    const { data, loading, error, reload } = useLoad(
        `${status}|${roleId}|${q}|${page}`,
        () =>
            fetchAdminStaff({
                status: status ?? undefined,
                roleId: roleId ?? undefined,
                q: q || undefined,
                page,
            }),
        "목록을 불러오지 못했어요",
    );
    const roles = roleList.data?.roles ?? [];
    const items = data?.items ?? [];

    return (
        <StaffFrame
            tab="staff"
            create={{
                label: "운영자 등록",
                mobileLabel: "등록",
                onClick: openRegister,
            }}
        >
            <div className="flex flex-col gap-3 md:flex-row md:flex-wrap md:items-center md:justify-between">
                <div className="hidden md:block">
                    <FilterChips
                        label="상태"
                        options={STATUS_FILTERS.map((filter) => ({
                            value: filter.value,
                            label: filter.label,
                            count: data?.counts[filter.countKey],
                        }))}
                        value={status}
                        onChange={(next) => {
                            setStatus(next);
                            setPage(0);
                        }}
                    />
                </div>
                <div className="flex gap-2">
                    <SelectField
                        aria-label="권한"
                        className="hidden md:block"
                        value={roleId ?? ""}
                        onChange={(event) => {
                            setRoleId(Number(event.target.value) || null);
                            setPage(0);
                        }}
                    >
                        <option value="">모든 권한</option>
                        {roles.map((role) => (
                            <option key={role.roleId} value={role.roleId}>
                                {role.roleName}
                            </option>
                        ))}
                    </SelectField>
                    <SearchField
                        label="이름 검색"
                        placeholder="이름으로 찾기"
                        widthClass="w-full md:w-50 lg:w-70"
                        onSearch={(keyword) => {
                            setQ(keyword);
                            setPage(0);
                        }}
                    />
                </div>
            </div>

            <ListState
                error={error}
                loading={loading}
                loadingLabel="운영자 목록을 불러오는 중이에요"
                empty={items.length === 0}
                emptyText="조건에 맞는 운영자가 없어요."
            >
                <div className={TABLE_WRAP_CLASS}>
                    <table className="w-full border-collapse">
                        <thead>
                            <tr>
                                <th className={TH_CLASS}>이름</th>
                                <th className={TH_CLASS}>이메일</th>
                                <th className={TH_CLASS}>권한</th>
                                <th className={TH_CLASS}>인증 앱</th>
                                <th className={TH_CLASS}>상태</th>
                                <th
                                    className={`${TH_CLASS} hidden lg:table-cell`}
                                >
                                    마지막 로그인
                                </th>
                            </tr>
                        </thead>
                        <tbody>
                            {items.map((staff) => (
                                <tr
                                    key={staff.userId}
                                    className="cursor-pointer hover:bg-bg-subtle"
                                    onClick={() => setSelected(staff)}
                                >
                                    <td className={`${TD_CLASS} font-bold`}>
                                        <button type="button">
                                            {staff.userName}
                                            {staff.self && (
                                                <span className="font-normal text-text-tertiary">
                                                    {" "}
                                                    (나)
                                                </span>
                                            )}
                                        </button>
                                    </td>
                                    <td
                                        className={`${TD_CLASS} text-text-secondary`}
                                    >
                                        {staff.email}
                                    </td>
                                    <td className={TD_CLASS}>
                                        <RoleBadge
                                            name={staff.roleName}
                                            roles={roles}
                                        />
                                    </td>
                                    <td
                                        className={`${TD_CLASS} text-text-secondary`}
                                    >
                                        {otpText(staff)}
                                    </td>
                                    <td className={TD_CLASS}>
                                        <span
                                            className={
                                                STATUS_TEXT_CLASS[staff.status]
                                            }
                                        >
                                            {STAFF_STATUS_LABEL[staff.status]}
                                        </span>
                                    </td>
                                    <td
                                        className={`${TD_CLASS} hidden text-text-secondary lg:table-cell`}
                                    >
                                        {lastLoginText(staff.lastLoginAt)}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
                <div className="flex flex-col gap-3 md:hidden">
                    {items.map((staff) => (
                        <ListCard
                            key={staff.userId}
                            onClick={() => setSelected(staff)}
                        >
                            <span className="flex items-center justify-between gap-2">
                                <strong className="text-body font-bold">
                                    {staff.userName}
                                    {staff.self && " (나)"}
                                </strong>
                                <RoleBadge
                                    name={staff.roleName}
                                    roles={roles}
                                />
                            </span>
                            <span className="text-label text-text-secondary">
                                {staff.email}
                            </span>
                            <span className="text-caption text-text-tertiary">
                                <span
                                    className={STATUS_TEXT_CLASS[staff.status]}
                                >
                                    {STAFF_STATUS_LABEL[staff.status]}
                                </span>{" "}
                                · 인증 앱 {otpText(staff)}
                            </span>
                        </ListCard>
                    ))}
                </div>
            </ListState>
            {data && (
                <Pagination
                    page={page}
                    totalPages={data.totalPages}
                    onChange={setPage}
                />
            )}
            {registering && (
                <StaffRegisterDialog
                    data={roleList.data}
                    onClose={() => setRegistering(false)}
                    onRegistered={reload}
                />
            )}
            {selected && (
                <StaffDetailDialog
                    staff={selected}
                    roles={roles}
                    onClose={() => setSelected(null)}
                    onChanged={reload}
                />
            )}
        </StaffFrame>
    );
}
