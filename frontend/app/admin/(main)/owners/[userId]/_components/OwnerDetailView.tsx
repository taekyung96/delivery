"use client";

import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { useMemo, useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { DetailState } from "@/components/common/DetailState";
import { InfoList } from "@/components/common/InfoList";
import { SectionCard } from "@/components/common/SectionCard";
import { useToast } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageHeader } from "@/components/layout/PageHeader";
import { PageBody } from "@/components/layout/PageBody";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";
import { useLoad } from "@/hooks/useLoad";
import {
    activateOwner,
    fetchOwnerDetail,
    reissuePasswordSetupLink,
} from "@/lib/api/adminOwner";
import { messageOf } from "@/lib/api/client";
import {
    OWNER_STATUS_BADGE_VARIANT,
    OWNER_STATUS_LABEL,
} from "@/lib/constants/ownerStatus";
import { categoryLabel } from "@/lib/utils/categoryLabel";
import { formatFullDate, formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { loginFailureLabel } from "@/lib/utils/loginFailureLabel";
import { OwnerSuspendDialog } from "./OwnerSuspendDialog";

const BACK = { href: "/admin/owners", label: "사장님 관리로 돌아가기" };

/**
 * 사장님 상세 화면 본문. "/admin/owners/{userId}" 경로.
 * 계정 정보·계정 관리(설정 링크 재발송·정지·정지 해제)·가게·최근 로그인 기록을 보여준다.
 */
export function OwnerDetailView({ userId }: { userId: number }) {
    const { codes } = useCodes("STORE_CATEGORY");
    const { showToast } = useToast();
    const {
        data: owner,
        loading,
        error: loadError,
        reload: load,
    } = useLoad(
        String(userId),
        () => fetchOwnerDetail(userId),
        "사장님 정보를 불러오지 못했어요",
    );

    const resendAction = useAsyncAction();
    const activateAction = useAsyncAction();
    const [suspendOpen, setSuspendOpen] = useState(false);

    async function handleResend() {
        try {
            const result = await resendAction.run(() =>
                reissuePasswordSetupLink(userId),
            );
            if (!result) {
                return;
            }
            showToast(
                result.mailSent
                    ? {
                          variant: "success",
                          message:
                              "설정 링크를 다시 보냈어요. 이전 링크는 쓸 수 없어요",
                      }
                    : {
                          variant: "error",
                          message:
                              "메일을 보내지 못했어요. 잠시 후 다시 시도해 주세요.",
                          action: { label: "다시 시도", onClick: handleResend },
                      },
            );
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "링크를 다시 보내지 못했어요"),
                action: { label: "다시 시도", onClick: handleResend },
            });
        }
    }

    async function handleActivate() {
        try {
            const ok = await activateAction.run(async () => {
                await activateOwner(userId);
                return true;
            });
            if (!ok) {
                return;
            }
            load();
            showToast({ variant: "success", message: "정지를 해제했어요" });
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "정지를 해제하지 못했어요"),
            });
        }
    }

    // 모바일 위쪽 바를 뒤로가기 화살표 + 이름·배지로 바꾼다(시안 AdminMobileOwnerDetail) — 로딩 중엔
    // 이름을 아직 몰라 제목을 비워 둔다. 훅은 조건 없이 매 렌더 호출해야 해서 이른 반환보다 앞에 둔다
    // 제목 JSX를 이름·상태가 바뀔 때만 새로 만든다 — 매 렌더 새 객체면 위쪽 바 갱신이 무한 반복된다
    const ownerName = owner?.userName;
    const ownerStatus = owner?.ownerStatus;
    const topBarTitle = useMemo(
        () =>
            ownerName && ownerStatus ? (
                <>
                    {ownerName}
                    <Badge variant={OWNER_STATUS_BADGE_VARIANT[ownerStatus]}>
                        {OWNER_STATUS_LABEL[ownerStatus]}
                    </Badge>
                </>
            ) : undefined,
        [ownerName, ownerStatus],
    );
    useMobileTopBar({ backHref: "/admin/owners", title: topBarTitle });

    if (loading || loadError || !owner) {
        return (
            <>
                <PageHeader title={topBarTitle} back={BACK} />
                <DetailState
                    error={loading ? null : loadError}
                    errorTitle="사장님 정보를 불러오지 못했어요"
                    onRetry={load}
                />
            </>
        );
    }

    return (
        <>
            {/* 태블릿·PC 머리 줄 — 뒤로가기 아이콘 + 이름·배지 (사장님 주문 상세 시안과 같은 모양). 모바일은 위쪽 바가 대신 보여준다 */}
            <PageHeader title={topBarTitle} back={BACK} />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <div className="flex flex-col gap-4 md:grid md:grid-cols-2 md:items-start">
                        <div className="flex flex-col gap-4">
                            <SectionCard title="계정 정보">
                                <InfoList
                                    rows={[
                                        ["이메일", owner.userEmail],
                                        [
                                            "등록일",
                                            formatFullDate(owner.createdAt),
                                        ],
                                        [
                                            "비밀번호 설정일",
                                            owner.passwordChangedAt
                                                ? formatFullDateTime(
                                                      owner.passwordChangedAt,
                                                  )
                                                : "아직 설정하지 않았어요",
                                        ],
                                        [
                                            "마지막 로그인",
                                            owner.lastLoginAt
                                                ? formatFullDateTime(
                                                      owner.lastLoginAt,
                                                  )
                                                : "아직 로그인하지 않았어요",
                                        ],
                                    ]}
                                />
                            </SectionCard>

                            <SectionCard title="계정 관리">
                                {owner.ownerStatus === "SUSPENDED" ? (
                                    <>
                                        <p className="text-label text-text-secondary">
                                            정지된 계정이에요. 해제하면 사장님이
                                            다시 로그인할 수 있어요.
                                        </p>
                                        <div className="flex flex-wrap gap-2">
                                            <Button
                                                variant="primary"
                                                size="medium"
                                                onClick={handleActivate}
                                                loading={activateAction.pending}
                                            >
                                                정지 해제
                                            </Button>
                                        </div>
                                    </>
                                ) : (
                                    <>
                                        <p className="text-label text-text-secondary">
                                            비밀번호를 잊은 사장님에게는 설정
                                            링크를 다시 보내 주세요. 이전 링크는
                                            바로 쓸 수 없게 돼요.
                                        </p>
                                        <div className="flex flex-wrap gap-2">
                                            <Button
                                                variant="secondary"
                                                size="medium"
                                                onClick={handleResend}
                                                loading={resendAction.pending}
                                            >
                                                설정 링크 다시 보내기
                                            </Button>
                                            <Button
                                                variant="dangerOutline"
                                                size="medium"
                                                className="flex-1 md:flex-initial"
                                                onClick={() =>
                                                    setSuspendOpen(true)
                                                }
                                            >
                                                계정 정지
                                            </Button>
                                        </div>
                                    </>
                                )}
                            </SectionCard>
                        </div>

                        <div className="flex flex-col gap-4">
                            <SectionCard title="가게">
                                {owner.store ? (
                                    <InfoList
                                        rows={[
                                            [
                                                "가게 이름",
                                                owner.store.storeName,
                                            ],
                                            [
                                                "분류",
                                                categoryLabel(
                                                    codes,
                                                    owner.store.categoryCodes,
                                                ),
                                            ],
                                            [
                                                "영업 상태",
                                                <StoreOpenStatus
                                                    key="open"
                                                    open={owner.store.open}
                                                />,
                                            ],
                                            [
                                                "주문 조건",
                                                `최소 ${formatPrice(owner.store.minOrderAmount)} · 배달팁 ${formatPrice(owner.store.deliveryFee)}`,
                                            ],
                                        ]}
                                    />
                                ) : (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 가게를 등록하지 않았어요
                                    </p>
                                )}
                            </SectionCard>

                            <SectionCard title="최근 로그인 기록">
                                {owner.recentLogins.length === 0 ? (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 로그인한 적이 없어요
                                    </p>
                                ) : (
                                    <div className="overflow-x-auto">
                                        <table className="w-full border-collapse">
                                            <thead>
                                                <tr>
                                                    <th className="h-10 border-b border-border-default px-1 text-left text-caption font-medium text-text-tertiary">
                                                        일시
                                                    </th>
                                                    <th className="h-10 border-b border-border-default px-1 text-left text-caption font-medium text-text-tertiary">
                                                        결과
                                                    </th>
                                                    <th className="h-10 border-b border-border-default px-1 text-left text-caption font-medium text-text-tertiary">
                                                        IP
                                                    </th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                {owner.recentLogins.map(
                                                    (login, index) => (
                                                        <tr
                                                            key={`${login.loginAt}-${index}`}
                                                        >
                                                            <td className="h-11 whitespace-nowrap border-b border-bg-muted px-1 text-label tabular-nums">
                                                                {formatFullDateTime(
                                                                    login.loginAt,
                                                                )}
                                                            </td>
                                                            <td
                                                                className={`h-11 border-b break-keep border-bg-muted px-1 text-label font-bold tabular-nums ${login.success ? "text-success" : "text-danger-text"}`}
                                                            >
                                                                {login.success
                                                                    ? "성공"
                                                                    : loginFailureLabel(
                                                                          login.failureReason,
                                                                      )}
                                                            </td>
                                                            <td className="h-11 whitespace-nowrap border-b border-bg-muted px-1 text-label text-text-secondary tabular-nums">
                                                                {login.maskedIp}
                                                            </td>
                                                        </tr>
                                                    ),
                                                )}
                                            </tbody>
                                        </table>
                                    </div>
                                )}
                            </SectionCard>
                        </div>
                    </div>
                </div>

                <OwnerSuspendDialog
                    open={suspendOpen}
                    onClose={() => setSuspendOpen(false)}
                    userId={userId}
                    userName={owner.userName}
                    onSuspended={() => {
                        setSuspendOpen(false);
                        load();
                    }}
                />
            </PageBody>
        </>
    );
}
