"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { useState } from "react";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { ListToolbar } from "@/components/common/ListToolbar";
import { Pagination } from "@/components/common/Pagination";
import { PeriodField } from "@/components/common/PeriodField";
import { SearchField } from "@/components/common/SearchField";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchLoginHistories } from "@/lib/api/adminQuery";
import {
    SOCIAL_LOGIN_LABEL,
    USER_ROLE_LABEL,
} from "@/lib/constants/loginHistory";
import { formatFullDateTimeSeconds } from "@/lib/utils/formatDateTime";
import { loginFailureLabel } from "@/lib/utils/loginFailureLabel";
import { recentPeriod } from "@/lib/utils/seoulTime";
import type { LoginHistoryItem, LoginResult } from "@/types/adminQuery";
import type { DatePeriod } from "@/types/period";

const RESULT_FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "SUCCESS", label: "성공", countKey: "success" },
    { value: "FAIL", label: "실패", countKey: "fail" },
] as const;

/** 이메일 칸. 간편 로그인은 방식을, 가입하지 않은 이메일은 그 사실을 보여준다. */
function emailText(item: LoginHistoryItem): string {
    if (item.loginType !== "EMAIL") {
        return SOCIAL_LOGIN_LABEL[item.loginType];
    }
    return item.maskedEmail ?? "가입하지 않은 이메일";
}

function ResultText({ item }: { item: LoginHistoryItem }) {
    return (
        <span
            className={`font-bold ${item.success ? "text-success" : "text-danger-text"}`}
        >
            {item.success ? "성공" : loginFailureLabel(item.failureReason)}
        </span>
    );
}

/** 로그인 이력 목록. 결과·기간·검색으로 좁힌다. */
export function LoginsPage() {
    const menuName = useAdminMenuName("LOGIN_HISTORY");
    const [result, setResult] = useState<LoginResult | null>(null);
    const [period, setPeriod] = useState<DatePeriod | null>(() =>
        recentPeriod(7),
    );
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([result, period, q, page]),
        () =>
            fetchLoginHistories({
                result: result ?? undefined,
                ...period,
                q,
                page,
            }),
        "이력을 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListToolbar
                        onReset={() => {
                            setResult(null);
                            setPeriod(recentPeriod(7));
                            setQ("");
                            setPage(0);
                        }}
                        filters={
                            <FilterChips<LoginResult | null>
                                label="결과"
                                options={RESULT_FILTERS.map((filter) => ({
                                    value: filter.value,
                                    label: filter.label,
                                    count: data?.counts[filter.countKey],
                                }))}
                                value={result}
                                onChange={(next) => {
                                    setResult(next);
                                    setPage(0);
                                }}
                            />
                        }
                        period={
                            <PeriodField
                                label="로그인 날짜"
                                value={period}
                                onChange={(next) => {
                                    setPeriod(next);
                                    setPage(0);
                                }}
                            />
                        }
                        search={
                            <SearchField
                                heading="찾기"
                                label="이름 또는 이메일로 찾기"
                                placeholder="이름 또는 이메일로 찾기"
                                onSearch={(keyword) => {
                                    setQ(keyword);
                                    setPage(0);
                                }}
                            />
                        }
                    />
                    <ListState
                        error={error}
                        loading={loading}
                        loadingLabel="로그인 이력을 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="조건에 맞는 로그인 이력이 없어요."
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead>
                                    <tr>
                                        <th className={TH_CLASS}>일시</th>
                                        <th className={TH_CLASS}>이름</th>
                                        {/* 1280px 미만에서는 표가 넘치지 않게 이메일 열을 뺀다 */}
                                        <th
                                            className={`${TH_CLASS} hidden xl:table-cell`}
                                        >
                                            이메일
                                        </th>
                                        <th className={TH_CLASS}>역할</th>
                                        <th className={TH_CLASS}>결과</th>
                                        <th className={TH_CLASS}>IP</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr key={item.historyId}>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {formatFullDateTimeSeconds(
                                                    item.loginAt,
                                                )}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary`}
                                            >
                                                {item.userName ?? "미확인"}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} hidden text-text-secondary xl:table-cell`}
                                            >
                                                {emailText(item)}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary`}
                                            >
                                                {item.userRole
                                                    ? USER_ROLE_LABEL[
                                                          item.userRole
                                                      ]
                                                    : "미확인"}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <ResultText item={item} />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary tabular-nums`}
                                            >
                                                {item.maskedIp}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                        <div className="flex flex-col gap-3 md:hidden">
                            {items.map((item) => (
                                <ListCard key={item.historyId}>
                                    <span className="flex items-center justify-between gap-2">
                                        <strong className="text-body">
                                            {item.userName ?? emailText(item)}
                                        </strong>
                                        <span className="shrink-0 text-label">
                                            <ResultText item={item} />
                                        </span>
                                    </span>
                                    <span className="text-label text-text-secondary">
                                        {item.userName
                                            ? emailText(item)
                                            : "주소는 저장하지 않아요"}
                                    </span>
                                    <span className="text-caption text-text-tertiary">
                                        {item.userRole &&
                                            `${USER_ROLE_LABEL[item.userRole]} · `}
                                        {item.maskedIp} ·{" "}
                                        <span className="whitespace-nowrap">
                                            {formatFullDateTimeSeconds(
                                                item.loginAt,
                                            )}
                                        </span>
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
                    <p className="text-caption text-text-tertiary">
                        IP는 앞부분만 보여 줘요. 가입하지 않은 이메일은 주소를
                        저장하지 않아 보여 줄 수 없어요.
                    </p>
                </div>
            </PageBody>
        </>
    );
}
