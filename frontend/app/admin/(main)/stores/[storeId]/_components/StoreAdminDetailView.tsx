"use client";

import Link from "next/link";
import { useMemo } from "react";
import { Badge } from "@/components/common/Badge";
import { DetailState } from "@/components/common/DetailState";
import { InfoList } from "@/components/common/InfoList";
import { ListCard } from "@/components/common/ListCard";
import { OrderBadges } from "@/components/common/OrderBadges";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import { PictureFrame } from "@/components/common/PictureFrame";
import { SectionCard } from "@/components/common/SectionCard";
import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { TD_CLASS, TH_CLASS } from "@/components/common/tableClass";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useCodes } from "@/hooks/useCodes";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminStore } from "@/lib/api/adminQuery";
import { categoryLabel } from "@/lib/utils/categoryLabel";
import { formatFullDate, formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";

/** 운영자 가게 상세. "/admin/stores/{storeId}" 경로. 조회만 한다. */
export function StoreAdminDetailView({ storeId }: { storeId: number }) {
    const { codes } = useCodes("STORE_CATEGORY");
    const {
        data: store,
        error,
        reload,
    } = useLoad(
        String(storeId),
        () => fetchAdminStore(storeId),
        "가게를 불러오지 못했어요",
    );

    const storeName = store?.storeName;
    const open = store?.open ?? false;
    const title = useMemo(
        () =>
            storeName ? (
                <>
                    {storeName}
                    <span className="text-label">
                        <StoreOpenStatus open={open} />
                    </span>
                </>
            ) : undefined,
        [storeName, open],
    );
    useMobileTopBar({ backHref: "/admin/stores", title });

    return (
        <>
            <PageHeader
                title={title}
                back={{
                    href: "/admin/stores",
                    label: "가게 조회로 돌아가기",
                }}
            />
            {!store ? (
                <DetailState
                    error={error}
                    errorTitle="가게를 불러오지 못했어요"
                    onRetry={reload}
                />
            ) : (
                <PageBody>
                    <div className="flex flex-col gap-3 lg:grid lg:grid-cols-2 lg:items-start lg:gap-4">
                        <SectionCard title="가게 정보">
                            <PictureFrame
                                src={store.imageUrl}
                                alt={`${store.storeName} 대표 사진`}
                                placeholderLabel="가게 대표 사진"
                            />
                            <InfoList
                                rows={[
                                    [
                                        "분류",
                                        categoryLabel(
                                            codes,
                                            store.categoryCodes,
                                        ),
                                    ],
                                    [
                                        "사장님",
                                        <Link
                                            key="owner"
                                            href={`/admin/owners/${store.ownerUserId}`}
                                            className="font-bold text-primary underline"
                                        >
                                            {store.ownerName}
                                        </Link>,
                                    ],
                                    [
                                        "주문 조건",
                                        `최소 ${formatPrice(store.minOrderAmount)} · 배달팁 ${formatPrice(store.deliveryFee)}`,
                                    ],
                                    ["등록일", formatFullDate(store.createdAt)],
                                ]}
                            />
                        </SectionCard>
                        <div className="flex min-w-0 flex-col gap-3 lg:gap-4">
                            <SectionCard title={`메뉴 ${store.menus.length}개`}>
                                {store.menus.length === 0 ? (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 등록한 메뉴가 없어요.
                                    </p>
                                ) : (
                                    <div className="overflow-x-auto rounded-xl border border-border-default">
                                        <table className="w-full border-collapse">
                                            <thead>
                                                <tr>
                                                    <th className={TH_CLASS}>
                                                        메뉴
                                                    </th>
                                                    <th
                                                        className={`${TH_CLASS} text-right`}
                                                    >
                                                        가격
                                                    </th>
                                                    <th className={TH_CLASS}>
                                                        상태
                                                    </th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                {store.menus.map((menu) => (
                                                    <tr key={menu.menuId}>
                                                        <td
                                                            className={`${TD_CLASS} whitespace-normal!`}
                                                        >
                                                            {menu.menuName}
                                                        </td>
                                                        <td
                                                            className={`${TD_CLASS} text-right tabular-nums`}
                                                        >
                                                            {formatPrice(
                                                                menu.menuPrice,
                                                            )}
                                                        </td>
                                                        <td
                                                            className={TD_CLASS}
                                                        >
                                                            <Badge
                                                                variant={
                                                                    menu.soldOut
                                                                        ? "danger"
                                                                        : "neutral"
                                                                }
                                                            >
                                                                {menu.soldOut
                                                                    ? "품절"
                                                                    : "판매 중"}
                                                            </Badge>
                                                        </td>
                                                    </tr>
                                                ))}
                                            </tbody>
                                        </table>
                                    </div>
                                )}
                            </SectionCard>
                            <SectionCard
                                title="최근 주문"
                                action={
                                    <Link
                                        href={`/admin/orders?q=${encodeURIComponent(store.storeName)}`}
                                        className="flex min-h-11 items-center text-label text-text-secondary underline"
                                    >
                                        전체 보기
                                    </Link>
                                }
                            >
                                {store.recentOrders.length === 0 ? (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 주문이 없어요.
                                    </p>
                                ) : (
                                    <>
                                        {/* 두 칸 배치의 좁은 폭(1280px 미만)에서는 표 대신 카드로 보여준다 */}
                                        <div className="hidden overflow-x-auto rounded-xl border border-border-default xl:block">
                                            <table className="w-full border-collapse">
                                                <thead>
                                                    <tr>
                                                        {[
                                                            "주문번호",
                                                            "상태",
                                                            "금액",
                                                            "접수",
                                                        ].map((head) => (
                                                            <th
                                                                key={head}
                                                                className={`${TH_CLASS} px-1.5!`}
                                                            >
                                                                {head}
                                                            </th>
                                                        ))}
                                                    </tr>
                                                </thead>
                                                <tbody>
                                                    {store.recentOrders.map(
                                                        (order) => (
                                                            <tr
                                                                key={
                                                                    order.orderId
                                                                }
                                                            >
                                                                <td
                                                                    className={`${TD_CLASS} px-1.5! text-label! font-bold`}
                                                                >
                                                                    <Link
                                                                        href={`/admin/orders/${order.orderId}`}
                                                                        className="text-text-primary"
                                                                    >
                                                                        {
                                                                            order.orderNo
                                                                        }
                                                                    </Link>
                                                                    {order.testOrder && (
                                                                        <span className="block">
                                                                            <Badge variant="neutral">
                                                                                테스트
                                                                            </Badge>
                                                                        </span>
                                                                    )}
                                                                </td>
                                                                <td
                                                                    className={`${TD_CLASS} px-1.5! text-label!`}
                                                                >
                                                                    <OrderStatusBadge
                                                                        status={
                                                                            order.status
                                                                        }
                                                                        label={
                                                                            order.statusLabel
                                                                        }
                                                                    />
                                                                </td>
                                                                <td
                                                                    className={`${TD_CLASS} px-1.5! text-label! tabular-nums`}
                                                                >
                                                                    {formatPrice(
                                                                        order.totalAmount,
                                                                    )}
                                                                </td>
                                                                <td
                                                                    className={`${TD_CLASS} px-1.5! text-label! text-text-secondary tabular-nums`}
                                                                >
                                                                    {formatFullDateTime(
                                                                        order.orderedAt,
                                                                    )}
                                                                </td>
                                                            </tr>
                                                        ),
                                                    )}
                                                </tbody>
                                            </table>
                                        </div>
                                        <div className="flex flex-col gap-3 xl:hidden">
                                            {store.recentOrders.map((order) => (
                                                <ListCard
                                                    key={order.orderId}
                                                    href={`/admin/orders/${order.orderId}`}
                                                >
                                                    <span className="flex items-start justify-between gap-2">
                                                        <strong className="text-body-sm">
                                                            {order.orderNo}
                                                        </strong>
                                                        <OrderBadges
                                                            {...order}
                                                        />
                                                    </span>
                                                    <span className="text-caption text-text-tertiary">
                                                        {formatPrice(
                                                            order.totalAmount,
                                                        )}{" "}
                                                        ·{" "}
                                                        {formatFullDateTime(
                                                            order.orderedAt,
                                                        )}
                                                    </span>
                                                </ListCard>
                                            ))}
                                        </div>
                                    </>
                                )}
                            </SectionCard>
                        </div>
                    </div>
                </PageBody>
            )}
        </>
    );
}
