"use client";

import Link from "next/link";
import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { FilterChips } from "@/components/common/FilterChips";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { SearchField } from "@/components/common/SearchField";
import { TD_CLASS, TH_CLASS } from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchMailTemplates } from "@/lib/api/adminMail";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import type { MailTemplateSummary, MailTemplateType } from "@/types/adminMail";
import { MailSection } from "../../_components/MailSection";

const TYPE_LABEL: Record<MailTemplateType, string> = {
    CAMPAIGN: "캠페인용",
    SYSTEM: "자동 발송",
};

function TypeBadge({ item }: { item: MailTemplateSummary }) {
    return <Badge variant="neutral">{TYPE_LABEL[item.type]}</Badge>;
}

/** 템플릿 목록. 태블릿·PC는 표, 모바일은 카드. */
export function TemplatesPage() {
    const { data, loading, error } = useLoad(
        "",
        fetchMailTemplates,
        "목록을 불러오지 못했어요",
    );
    const [type, setType] = useState<MailTemplateType | null>(null);
    const [keyword, setKeyword] = useState("");
    // 템플릿은 수가 적어 화면에서 거른다
    const items = loading
        ? null
        : data?.filter(
              (item) =>
                  (type === null || item.type === type) &&
                  item.templateName.includes(keyword),
          );
    const count = (value: MailTemplateType) =>
        data?.filter((item) => item.type === value).length;

    return (
        <MailSection
            create={{
                label: "템플릿 만들기",
                href: "/admin/mail/templates/new",
            }}
        >
            <div className="flex flex-col-reverse gap-3 md:flex-row md:items-center md:justify-between">
                <FilterChips<MailTemplateType | null>
                    label="구분"
                    options={[
                        { value: null, label: "전체", count: data?.length },
                        ...(["CAMPAIGN", "SYSTEM"] as const).map((value) => ({
                            value,
                            label: TYPE_LABEL[value],
                            count: count(value),
                        })),
                    ]}
                    value={type}
                    onChange={setType}
                />
                <SearchField
                    label="템플릿 이름 검색"
                    placeholder="템플릿 이름으로 찾기"
                    onSearch={setKeyword}
                />
            </div>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            {loading && (
                <ListSkeleton label="템플릿 목록을 불러오는 중이에요" />
            )}
            {items && items.length === 0 && (
                <p className="text-body-sm text-text-secondary">
                    조건에 맞는 템플릿이 없어요.
                </p>
            )}
            {items && items.length > 0 && (
                <>
                    <div className="hidden overflow-x-auto rounded-xl border border-border-default md:block">
                        <table className="w-full border-collapse">
                            <thead>
                                <tr>
                                    <th className={TH_CLASS}>템플릿</th>
                                    <th className={TH_CLASS}>구분</th>
                                    <th className={TH_CLASS}>치환문자</th>
                                    <th className={TH_CLASS}>마지막 수정</th>
                                </tr>
                            </thead>
                            <tbody>
                                {items.map((item) => (
                                    <tr key={item.templateCode}>
                                        <td className={`${TD_CLASS} font-bold`}>
                                            <Link
                                                href={`/admin/mail/templates/${item.templateCode}`}
                                            >
                                                {item.templateName}
                                            </Link>
                                        </td>
                                        <td className={TD_CLASS}>
                                            <TypeBadge item={item} />
                                        </td>
                                        {/* 치환문자가 많으면 줄을 바꿔 표가 넘치지 않게 한다 */}
                                        <td
                                            className={`${TD_CLASS} whitespace-normal! text-text-secondary`}
                                        >
                                            {item.variableLabels.join(" · ")}
                                        </td>
                                        <td
                                            className={`${TD_CLASS} text-text-secondary tabular-nums`}
                                        >
                                            {formatFullDateTime(item.updatedAt)}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                    <div className="flex flex-col gap-3 md:hidden">
                        {items.map((item) => (
                            <Link
                                key={item.templateCode}
                                href={`/admin/mail/templates/${item.templateCode}`}
                                className="flex flex-col gap-2 rounded-xl border border-border-default p-4"
                            >
                                <span className="flex items-center justify-between gap-2">
                                    <strong className="text-body">
                                        {item.templateName}
                                    </strong>
                                    <TypeBadge item={item} />
                                </span>
                                <span className="text-label text-text-secondary">
                                    {item.variableLabels.join(" · ")}
                                </span>
                                <span className="text-caption text-text-tertiary">
                                    마지막 수정{" "}
                                    {formatFullDateTime(item.updatedAt)}
                                </span>
                            </Link>
                        ))}
                    </div>
                </>
            )}
            <p className="text-caption text-text-tertiary">
                자동 발송 템플릿은 가입 같은 기능이 보내는 메일이라 내용만 고칠
                수 있어요. 지우거나 치환문자를 더할 수 없어요.
            </p>
        </MailSection>
    );
}
