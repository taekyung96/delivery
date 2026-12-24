"use client";

import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { EmptyState } from "@/components/common/EmptyState";
import { FilterChips } from "@/components/common/FilterChips";
import { LoadError } from "@/components/common/LoadError";
import { Logo } from "@/components/common/Logo";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { CartIcon } from "@/components/layout/CustomerIcons";
import { CustomerFooter } from "@/components/layout/CustomerFooter";
import { CustomerTabs } from "@/components/layout/CustomerTabs";
import { PageSlide } from "@/components/layout/PageSlide";
import { useCodes } from "@/hooks/useCodes";
import { useLoad } from "@/hooks/useLoad";
import { fetchStores } from "@/lib/api/customerStore";
import { SERVICE_NAME } from "@/lib/constants/service";
import { LoginReturn } from "./LoginReturn";
import { StoreCard } from "./StoreCard";

const GRID_CLASS =
    "flex flex-col md:grid md:grid-cols-2 md:gap-6 lg:grid-cols-3";

const BOWL_ICON = (
    <svg
        viewBox="0 0 24 24"
        aria-hidden="true"
        className="size-8"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
    >
        <path d="M3 11h18a9 9 0 0 1-18 0zM8 7c0-1.5 1-2 1-3M12 7c0-1.5 1-2 1-3M16 7c0-1.5 1-2 1-3" />
    </svg>
);

/** 분류 칩으로 거르는 가게 목록. */
export function StoreListView() {
    const { codes } = useCodes("STORE_CATEGORY");
    const { data, error, reload } = useLoad(
        "stores",
        fetchStores,
        "가게를 불러오지 못했어요",
    );
    const [category, setCategory] = useState("");
    const stores = data?.filter(
        (store) => !category || store.categoryCodes.includes(category),
    );
    const categoryName = codes.find((c) => c.code === category)?.codeName;

    return (
        <PageSlide>
            <LoginReturn />
            <header className="flex h-14 shrink-0 items-center justify-between pr-2 pl-6 lg:hidden">
                <Link href="/" aria-label={`${SERVICE_NAME} 홈`}>
                    <Logo size="sidebar" />
                </Link>
                <Link
                    href="/cart"
                    aria-label="장바구니"
                    className="flex size-11 items-center justify-center"
                >
                    <CartIcon />
                </Link>
            </header>
            <main className="mx-auto flex w-full max-w-300 flex-1 flex-col gap-4 pt-4 lg:gap-6 lg:pt-8 lg:pb-10">
                <FilterChips
                    label="가게 분류"
                    className="px-6 lg:flex-wrap"
                    options={[
                        { value: "", label: "전체" },
                        ...codes
                            .filter((c) => c.use)
                            .map((c) => ({ value: c.code, label: c.codeName })),
                    ]}
                    value={category}
                    onChange={setCategory}
                />
                {error ? (
                    <LoadError onRetry={reload} />
                ) : !stores ? (
                    <SkeletonGroup
                        label="가게 목록을 불러오는 중이에요"
                        className={`px-6 pt-4 ${GRID_CLASS}`}
                    >
                        {[0, 1, 2, 3].map((row) => (
                            <div
                                key={row}
                                className="flex gap-3 py-3 md:flex-col md:py-0"
                            >
                                <Skeleton className="size-18 md:h-40 md:w-full" />
                                <div className="flex flex-1 flex-col justify-center gap-2">
                                    <Skeleton className="h-4 w-1/2" />
                                    <Skeleton className="h-3 w-3/4" />
                                </div>
                            </div>
                        ))}
                    </SkeletonGroup>
                ) : stores.length === 0 ? (
                    <EmptyState
                        plain
                        icon={BOWL_ICON}
                        title={`지금 주문할 수 있는 ${categoryName ? `${categoryName} ` : ""}가게가 없어요`}
                        description="다른 메뉴를 둘러보거나 잠시 후 다시 확인해 주세요"
                        action={
                            category ? (
                                <Button
                                    variant="secondary"
                                    size="medium"
                                    onClick={() => setCategory("")}
                                >
                                    전체 가게 보기
                                </Button>
                            ) : undefined
                        }
                    />
                ) : (
                    <section className="flex flex-col gap-1 px-6 pt-2 md:gap-4">
                        <h1 className="text-heading font-bold lg:text-title-2">
                            지금 주문할 수 있는 가게
                        </h1>
                        <div className={GRID_CLASS}>
                            {stores.map((store) => (
                                <StoreCard
                                    key={store.storeId}
                                    store={store}
                                    codes={codes}
                                />
                            ))}
                        </div>
                    </section>
                )}
            </main>
            <CustomerFooter className="lg:hidden" />
            <CustomerTabs active="home" />
        </PageSlide>
    );
}
