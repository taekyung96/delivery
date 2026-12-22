"use client";

import Link from "next/link";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { TD_CLASS, TH_CLASS } from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchMailTemplates } from "@/lib/api/adminMail";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { MailSection } from "../../_components/MailSection";

/** 템플릿 목록. 태블릿·PC는 표, 모바일은 카드. */
export function TemplatesPage() {
    const { data, loading, error } = useLoad(
        "",
        fetchMailTemplates,
        "목록을 불러오지 못했어요",
    );
    const items = loading ? null : data;

    return (
        <MailSection>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            {loading && (
                <ListSkeleton label="템플릿 목록을 불러오는 중이에요" />
            )}
            {items && (
                <>
                    <div className="hidden overflow-x-auto rounded-xl border border-border-default md:block">
                        <table className="w-full border-collapse">
                            <thead>
                                <tr>
                                    <th className={TH_CLASS}>템플릿</th>
                                    <th className={TH_CLASS}>제목</th>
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
                                            {item.subject}
                                        </td>
                                        <td
                                            className={`${TD_CLASS} text-text-secondary`}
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
                                <strong className="text-body">
                                    {item.templateName}
                                </strong>
                                <span className="text-label text-text-secondary">
                                    {item.subject}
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
                템플릿은 메일을 보내는 기능과 함께 추가돼요. 여기서는 내용만
                고쳐요.
            </p>
        </MailSection>
    );
}
