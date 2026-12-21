"use client";

import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PageLoading } from "@/components/common/PageLoading";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageHeader } from "@/components/layout/PageHeader";
import { PageBody } from "@/components/layout/PageBody";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";
import {
    activateOwner,
    fetchOwnerDetail,
    reissuePasswordSetupLink,
} from "@/lib/api/adminOwner";
import { ApiError } from "@/lib/api/client";
import {
    OWNER_STATUS_BADGE_VARIANT,
    OWNER_STATUS_LABEL,
} from "@/lib/constants/ownerStatus";
import {
    formatFullDate,
    formatFullDateTime,
    formatShortDateTime,
} from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { loginFailureLabel } from "@/lib/utils/loginFailureLabel";
import type { OwnerDetail } from "@/types/adminOwner";
import { OwnerSuspendDialog } from "./OwnerSuspendDialog";

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

/** 카드 하나(제목 + 내용)의 공통 틀. 이 화면 안 4개 카드가 모양을 그대로 공유한다. */
function SectionCard({
    title,
    children,
}: {
    title: string;
    children: ReactNode;
}) {
    return (
        <section className="flex flex-col gap-3 rounded-xl border border-border-default p-5">
            <h2 className="text-subheading font-bold text-text-primary">
                {title}
            </h2>
            {children}
        </section>
    );
}

/**
 * 사장님 상세 화면 본문. "/admin/owners/{userId}" 경로.
 * 계정 정보·계정 관리(설정 링크 재발송·정지·정지 해제)·가게·최근 로그인 기록을 보여준다.
 */
export function OwnerDetailView({ userId }: { userId: number }) {
    const { codes } = useCodes("STORE_CATEGORY");
    const [owner, setOwner] = useState<OwnerDetail | null>(null);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);

    const resendAction = useAsyncAction();
    const [resendMessage, setResendMessage] = useState<string | null>(null);
    const [resendError, setResendError] = useState<string | null>(null);

    const activateAction = useAsyncAction();
    const [activateError, setActivateError] = useState<string | null>(null);

    const [suspendOpen, setSuspendOpen] = useState(false);

    /** 처음 불러온 뒤 다시 불러올 때(정지·정지 해제 후) 쓴다. 이벤트 핸들러에서만 호출한다. */
    function load() {
        setLoading(true);
        setLoadError(null);
        fetchOwnerDetail(userId)
            .then(setOwner)
            .catch((err: unknown) =>
                setLoadError(messageOf(err, "사장님 정보를 불러오지 못했어요")),
            )
            .finally(() => setLoading(false));
    }

    // userId는 라우트 파라미터라 화면이 떠 있는 동안 바뀌지 않는다 — 처음 한 번만 불러온다.
    // loading·loadError는 useState 초기값이 이미 true·null이라 이 안에서 다시 설정하지 않는다
    // (useEffect 안에서 setState를 동기 호출하면 리렌더링이 중첩돼 경고가 난다).
    useEffect(() => {
        let active = true;
        fetchOwnerDetail(userId)
            .then((data) => {
                if (active) {
                    setOwner(data);
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setLoadError(
                        messageOf(err, "사장님 정보를 불러오지 못했어요"),
                    );
                }
            })
            .finally(() => {
                if (active) {
                    setLoading(false);
                }
            });
        return () => {
            active = false;
        };
    }, [userId]);

    async function handleResend() {
        setResendError(null);
        setResendMessage(null);
        try {
            const result = await resendAction.run(() =>
                reissuePasswordSetupLink(userId),
            );
            if (!result) {
                return;
            }
            setResendMessage(
                result.mailSent
                    ? "설정 링크를 다시 보냈어요."
                    : "메일을 보내지 못했어요. 잠시 후 다시 시도해 주세요.",
            );
        } catch (err) {
            setResendError(messageOf(err, "링크를 다시 보내지 못했어요"));
        }
    }

    async function handleActivate() {
        setActivateError(null);
        try {
            const ok = await activateAction.run(async () => {
                await activateOwner(userId);
                return true;
            });
            if (!ok) {
                return;
            }
            load();
        } catch (err) {
            setActivateError(messageOf(err, "정지를 해제하지 못했어요"));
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

    if (loading) {
        return (
            <PageBody>
                <PageLoading message="불러오는 중이에요" />
            </PageBody>
        );
    }

    if (loadError || !owner) {
        return (
            <PageBody>
                <NoticeBox
                    variant="warn"
                    title="사장님 정보를 불러오지 못했어요"
                    description={loadError ?? ""}
                />
            </PageBody>
        );
    }

    const categoryLabel = owner.store
        ? (codes.find((c) => c.code === owner.store?.categoryCode)?.codeName ??
          owner.store.categoryCode)
        : null;

    return (
        <>
            {/* 태블릿·PC 머리 줄 — 뒤로가기 아이콘 + 이름·배지 (사장님 주문 상세 시안과 같은 모양). 모바일은 위쪽 바가 대신 보여준다 */}
            <PageHeader
                title={topBarTitle}
                back={{
                    href: "/admin/owners",
                    label: "사장님 관리로 돌아가기",
                }}
            />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <div className="flex flex-col gap-4 md:grid md:grid-cols-2 md:items-start">
                        <div className="flex flex-col gap-4">
                            <SectionCard title="계정 정보">
                                <dl className="grid grid-cols-[120px_1fr] gap-x-3 gap-y-2 text-body-sm">
                                    <dt className="text-text-tertiary">
                                        이메일
                                    </dt>
                                    <dd className="text-text-primary">
                                        {owner.userEmail}
                                    </dd>
                                    <dt className="text-text-tertiary">
                                        등록일
                                    </dt>
                                    <dd className="text-text-primary">
                                        {formatFullDate(owner.createdAt)}
                                    </dd>
                                    <dt className="text-text-tertiary">
                                        비밀번호 설정일
                                    </dt>
                                    <dd className="text-text-primary">
                                        {owner.passwordChangedAt
                                            ? formatFullDateTime(
                                                  owner.passwordChangedAt,
                                              )
                                            : "아직 설정하지 않았어요"}
                                    </dd>
                                    <dt className="text-text-tertiary">
                                        마지막 로그인
                                    </dt>
                                    <dd className="text-text-primary">
                                        {owner.lastLoginAt
                                            ? formatFullDateTime(
                                                  owner.lastLoginAt,
                                              )
                                            : "아직 로그인하지 않았어요"}
                                    </dd>
                                </dl>
                            </SectionCard>

                            <SectionCard title="계정 관리">
                                {owner.ownerStatus === "SUSPENDED" ? (
                                    <>
                                        <p className="text-label text-text-secondary">
                                            정지된 계정이에요. 해제하면 사장님이
                                            다시 로그인할 수 있어요.
                                        </p>
                                        {activateError && (
                                            <p
                                                role="alert"
                                                className="text-caption text-danger-text"
                                            >
                                                {activateError}
                                            </p>
                                        )}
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
                                        {resendMessage && (
                                            <p
                                                role="status"
                                                className="text-caption text-success"
                                            >
                                                {resendMessage}
                                            </p>
                                        )}
                                        {resendError && (
                                            <p
                                                role="alert"
                                                className="text-caption text-danger-text"
                                            >
                                                {resendError}
                                            </p>
                                        )}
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
                                    <dl className="grid grid-cols-[120px_1fr] gap-x-3 gap-y-2 text-body-sm">
                                        <dt className="text-text-tertiary">
                                            가게 이름
                                        </dt>
                                        <dd className="text-text-primary">
                                            {owner.store.storeName}
                                        </dd>
                                        <dt className="text-text-tertiary">
                                            분류
                                        </dt>
                                        <dd className="text-text-primary">
                                            {categoryLabel}
                                        </dd>
                                        <dt className="text-text-tertiary">
                                            영업 상태
                                        </dt>
                                        <dd>
                                            <span
                                                className={`inline-flex items-center gap-2 font-bold ${owner.store.open ? "text-success" : "text-text-tertiary"}`}
                                            >
                                                <span
                                                    className={`size-2 rounded-full ${owner.store.open ? "bg-success" : "bg-text-tertiary"}`}
                                                />
                                                {owner.store.open
                                                    ? "영업 중"
                                                    : "준비 중"}
                                            </span>
                                        </dd>
                                        <dt className="text-text-tertiary">
                                            주문 조건
                                        </dt>
                                        <dd className="text-text-primary">
                                            최소{" "}
                                            {formatPrice(
                                                owner.store.minOrderAmount,
                                            )}{" "}
                                            · 배달팁{" "}
                                            {formatPrice(
                                                owner.store.deliveryFee,
                                            )}
                                        </dd>
                                    </dl>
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
                                                    <th className="h-10 border-b border-border-default px-3 text-left text-caption font-medium text-text-tertiary">
                                                        일시
                                                    </th>
                                                    <th className="h-10 border-b border-border-default px-3 text-left text-caption font-medium text-text-tertiary">
                                                        결과
                                                    </th>
                                                    <th className="h-10 border-b border-border-default px-3 text-left text-caption font-medium text-text-tertiary">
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
                                                            <td className="h-11 whitespace-nowrap border-b border-bg-muted px-3 text-label">
                                                                {formatShortDateTime(
                                                                    login.loginAt,
                                                                )}
                                                            </td>
                                                            <td
                                                                className={`h-11 whitespace-nowrap border-b border-bg-muted px-3 text-label font-bold ${login.success ? "text-success" : "text-danger-text"}`}
                                                            >
                                                                {login.success
                                                                    ? "성공"
                                                                    : loginFailureLabel(
                                                                          login.failureReason,
                                                                      )}
                                                            </td>
                                                            <td className="h-11 whitespace-nowrap border-b border-bg-muted px-3 text-label text-text-secondary">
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
