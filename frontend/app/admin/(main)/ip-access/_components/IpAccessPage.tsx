"use client";

import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { ListState } from "@/components/common/ListState";
import { SettingRow } from "@/components/common/SettingRow";
import { Switch } from "@/components/common/Switch";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { useToast } from "@/components/common/Toast";
import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import {
    changeIpRestriction,
    deleteAllowedIp,
    fetchIpAccess,
} from "@/lib/api/adminIpAccess";
import { changedText } from "@/lib/utils/changedText";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { objectParticle } from "@/lib/utils/koreanParticle";
import type { AllowedIp } from "@/types/adminIpAccess";
import { IpAddDialog } from "./IpAddDialog";

const MY_IP_HINT_ID = "my-ip-hint";

/** 열려 있는 창. add의 ip는 미리 채울 값이다. */
type OpenDialog =
    | { kind: "add"; ip: string }
    | { kind: "toggle" }
    | { kind: "delete"; item: AllowedIp };

function IpName({ item }: { item: AllowedIp }) {
    return (
        <span className="flex flex-wrap items-center gap-2">
            <strong className="break-all text-text-primary tabular-nums">
                {item.ip}
            </strong>
            {item.mine && <Badge variant="success">지금 내 IP</Badge>}
        </span>
    );
}

/** 운영자 페이지에 접속할 수 있는 IP를 관리하는 화면. 마스터 전용. */
export function IpAccessPage() {
    const menuName = useAdminMenuName("IP_ACCESS");
    const [dialog, setDialog] = useState<OpenDialog | null>(null);
    const { showToast } = useToast();
    const { data, loading, error, reload } = useLoad(
        "ip-access",
        fetchIpAccess,
        "접속 IP를 불러오지 못했어요",
    );
    const enabled = data?.enabled ?? false;
    const items = data?.items ?? [];
    const close = () => setDialog(null);

    function done(message: string) {
        close();
        showToast({ variant: "success", message });
        reload();
    }

    function deleteButton(item: AllowedIp) {
        return (
            <Button
                variant="outline"
                size="medium"
                aria-label={`${item.ip} 삭제`}
                onClick={() => setDialog({ kind: "delete", item })}
            >
                삭제
            </Button>
        );
    }

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <ListState
                    error={error}
                    // 저장 뒤 다시 불러올 때는 화면을 그대로 둔다
                    loading={loading && !data}
                    loadingLabel="접속 IP를 불러오는 중이에요"
                    empty={false}
                    emptyText=""
                >
                    {data && (
                        <div className="flex flex-col gap-4">
                            <section
                                aria-label="접속 제한"
                                className="rounded-xl border border-border-default px-4 py-1 md:px-5"
                            >
                                <SettingRow
                                    title="허용한 IP에서만 접속"
                                    description={`${enabled ? "" : "켜면 "}목록에 있는 IP에서만 운영자 페이지에 로그인하고 쓸 수 있어요.`}
                                    meta={changedText(
                                        data,
                                        enabled ? "켬" : "끔",
                                    )}
                                >
                                    <div className="flex shrink-0 items-center gap-2">
                                        <span className="text-caption text-text-tertiary">
                                            {enabled ? "켜짐" : "꺼짐"}
                                        </span>
                                        <Switch
                                            checked={enabled}
                                            onChange={() =>
                                                setDialog({ kind: "toggle" })
                                            }
                                            label="허용한 IP에서만 접속"
                                            disabled={
                                                !enabled && !data.myIpListed
                                            }
                                            describedBy={
                                                data.myIpListed
                                                    ? undefined
                                                    : MY_IP_HINT_ID
                                            }
                                        />
                                    </div>
                                </SettingRow>
                                <SettingRow
                                    title={
                                        <>
                                            지금 내 IP
                                            <Badge
                                                variant={
                                                    data.myIpListed
                                                        ? "success"
                                                        : "warning"
                                                }
                                            >
                                                {data.myIpListed
                                                    ? "목록에 있음"
                                                    : "목록에 없음"}
                                            </Badge>
                                        </>
                                    }
                                    description={
                                        <strong className="break-all text-text-primary tabular-nums">
                                            {data.myIp}
                                        </strong>
                                    }
                                    meta={
                                        data.myIpListed
                                            ? undefined
                                            : "제한을 켜려면 내 IP를 먼저 추가해 주세요."
                                    }
                                    metaId={MY_IP_HINT_ID}
                                >
                                    {!data.myIpListed && (
                                        <Button
                                            variant="outline"
                                            size="medium"
                                            className="shrink-0"
                                            onClick={() =>
                                                setDialog({
                                                    kind: "add",
                                                    ip: data.myIp,
                                                })
                                            }
                                        >
                                            내 IP 추가
                                        </Button>
                                    )}
                                </SettingRow>
                            </section>
                            <div className="mt-2 flex items-center justify-between gap-2">
                                <h2 className="text-subheading font-bold text-text-primary">
                                    허용한 IP{" "}
                                    <span className="font-medium text-text-tertiary">
                                        {items.length}
                                    </span>
                                </h2>
                                <Button
                                    size="medium"
                                    onClick={() =>
                                        setDialog({ kind: "add", ip: "" })
                                    }
                                >
                                    IP 추가
                                </Button>
                            </div>
                            {items.length === 0 ? (
                                <div className="flex flex-col items-center gap-1 rounded-xl border border-border-default px-5 py-10 text-center">
                                    <strong className="text-body text-text-primary">
                                        추가한 IP가 없어요
                                    </strong>
                                    <span className="text-body-sm break-keep text-text-secondary">
                                        사무실이나 VPN처럼 늘 같은 IP를 추가해
                                        주세요.
                                    </span>
                                </div>
                            ) : (
                                <>
                                    <div className={TABLE_WRAP_CLASS}>
                                        <table className="w-full border-collapse">
                                            <thead>
                                                <tr>
                                                    <th className={TH_CLASS}>
                                                        IP
                                                    </th>
                                                    <th className={TH_CLASS}>
                                                        메모
                                                    </th>
                                                    <th className={TH_CLASS}>
                                                        추가한 사람
                                                    </th>
                                                    {/* 1280px 미만에서는 표가 넘치지 않게 일시 열을 뺀다 */}
                                                    <th
                                                        className={`${TH_CLASS} hidden xl:table-cell`}
                                                    >
                                                        추가한 일시
                                                    </th>
                                                    <th className={TH_CLASS}>
                                                        <span className="sr-only">
                                                            삭제
                                                        </span>
                                                    </th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                {items.map((item) => (
                                                    <tr key={item.allowedIpId}>
                                                        <td
                                                            className={TD_CLASS}
                                                        >
                                                            <IpName
                                                                item={item}
                                                            />
                                                        </td>
                                                        <td
                                                            className={TD_CLASS}
                                                        >
                                                            {item.memo}
                                                        </td>
                                                        <td
                                                            className={`${TD_CLASS} text-text-secondary`}
                                                        >
                                                            {item.addedByName}
                                                        </td>
                                                        <td
                                                            className={`${TD_CLASS} hidden text-text-secondary tabular-nums xl:table-cell`}
                                                        >
                                                            {formatFullDateTime(
                                                                item.addedAt,
                                                            )}
                                                        </td>
                                                        <td
                                                            className={`${TD_CLASS} py-2`}
                                                        >
                                                            <div className="flex justify-end">
                                                                {enabled &&
                                                                item.mine ? (
                                                                    <span className="text-caption text-text-tertiary">
                                                                        제한을
                                                                        끄면
                                                                        삭제할
                                                                        수
                                                                        있어요
                                                                    </span>
                                                                ) : (
                                                                    deleteButton(
                                                                        item,
                                                                    )
                                                                )}
                                                            </div>
                                                        </td>
                                                    </tr>
                                                ))}
                                            </tbody>
                                        </table>
                                    </div>
                                    <ul className="flex flex-col gap-3 md:hidden">
                                        {items.map((item) => (
                                            <li
                                                key={item.allowedIpId}
                                                className="flex items-center gap-3 rounded-xl border border-border-default p-4"
                                            >
                                                <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                                                    <span className="text-body">
                                                        <IpName item={item} />
                                                    </span>
                                                    <span className="text-label text-text-secondary">
                                                        {item.memo}
                                                    </span>
                                                    <span className="text-caption text-text-tertiary tabular-nums">
                                                        {item.addedByName} ·{" "}
                                                        {formatFullDateTime(
                                                            item.addedAt,
                                                        )}
                                                    </span>
                                                </div>
                                                {!(enabled && item.mine) &&
                                                    deleteButton(item)}
                                            </li>
                                        ))}
                                    </ul>
                                </>
                            )}
                            <p className="text-caption break-keep text-text-tertiary">
                                집 인터넷과 휴대폰은 IP가 바뀔 수 있어요. 바꾼
                                내용은 작업 기록에 남아요.
                            </p>
                        </div>
                    )}
                </ListState>
            </PageBody>
            {dialog?.kind === "add" && (
                <IpAddDialog
                    initialIp={dialog.ip}
                    onClose={close}
                    onAdded={() => done("IP를 추가했어요")}
                />
            )}
            {dialog?.kind === "toggle" && data && (
                <ConfirmDialog
                    open
                    onClose={close}
                    title={
                        enabled
                            ? "접속 제한을 끌까요?"
                            : "허용한 IP에서만 접속할까요?"
                    }
                    confirmLabel={enabled ? "끄기" : "켜기"}
                    variant="primary"
                    onConfirm={async () => {
                        await changeIpRestriction(!enabled);
                        done(
                            enabled
                                ? "접속 제한을 껐어요"
                                : "접속 제한을 켰어요",
                        );
                    }}
                    errorMessage="설정을 바꾸지 못했어요"
                >
                    <p className="text-body-sm break-keep text-text-secondary">
                        {enabled
                            ? "끄면 어느 IP에서나 운영자 페이지에 로그인할 수 있어요."
                            : `목록에 없는 IP를 쓰는 운영자는 바로 접속이 끊겨요. 지금 내 IP(${data.myIp})는 목록에 있어요.`}
                    </p>
                </ConfirmDialog>
            )}
            {dialog?.kind === "delete" && (
                <ConfirmDialog
                    open
                    onClose={close}
                    title={`${dialog.item.ip}${objectParticle(dialog.item.ip)} 삭제할까요?`}
                    confirmLabel="삭제"
                    onConfirm={async () => {
                        await deleteAllowedIp(dialog.item.allowedIpId);
                        done("IP를 삭제했어요");
                    }}
                    errorMessage="IP를 삭제하지 못했어요"
                >
                    <p className="text-body-sm break-keep text-text-secondary">
                        {enabled
                            ? `이 IP(${dialog.item.memo})를 쓰는 운영자는 바로 접속이 끊겨요.`
                            : `메모: ${dialog.item.memo}. 지금은 제한이 꺼져 있어 접속에는 영향이 없어요.`}
                    </p>
                </ConfirmDialog>
            )}
        </>
    );
}
