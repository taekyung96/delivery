"use client";

import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { NextIcon, PinIcon } from "@/components/layout/CustomerIcons";
import { CustomerTabs } from "@/components/layout/CustomerTabs";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { useLoad } from "@/hooks/useLoad";
import { fetchMyInfo } from "@/lib/api/my";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { SOCIAL_PROVIDERS } from "@/lib/constants/socialLogin";
import { clearCheckoutForm } from "@/lib/utils/checkoutForm";
import { NicknameDialog } from "./NicknameDialog";

/** 닉네임, 배송지 관리, 로그아웃. */
export function MyPageView() {
    const { data, error, reload } = useLoad(
        "my-info",
        fetchMyInfo,
        "내 정보를 불러오지 못했어요",
    );
    const [editing, setEditing] = useState(false);
    const loginLabel = SOCIAL_PROVIDERS.find(
        ({ id }) => id === data?.provider?.toLowerCase(),
    )?.loginLabel;

    return (
        <>
            <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
                <h1 className="px-6 pt-6 pb-4 text-title-2 font-bold">
                    내 정보
                </h1>
                {error ? (
                    <LoadError onRetry={reload} />
                ) : !data ? (
                    <PageLoading message="불러오는 중이에요" />
                ) : (
                    <>
                        <div className="flex items-center gap-3 border-b-8 border-bg-muted px-6 pb-6">
                            <span
                                aria-hidden="true"
                                className="flex size-14 shrink-0 items-center justify-center rounded-full bg-primary-subtle text-title-3 font-bold text-primary"
                            >
                                {[...data.userName][0]}
                            </span>
                            <span className="flex min-w-0 flex-1 flex-col">
                                <strong className="text-heading font-bold break-words">
                                    {data.userName}
                                </strong>
                                {loginLabel && (
                                    <span className="text-caption text-text-tertiary">
                                        {loginLabel}
                                    </span>
                                )}
                            </span>
                            <Button
                                variant="secondary"
                                size="medium"
                                className="shrink-0"
                                onClick={() => setEditing(true)}
                            >
                                닉네임 변경
                            </Button>
                        </div>
                        <div className="flex flex-col px-6 py-2">
                            <Link
                                href="/my/addresses"
                                className="flex min-h-15 items-center gap-3 text-body font-medium"
                            >
                                <span className="text-text-secondary">
                                    <PinIcon />
                                </span>
                                <span className="flex-1">배송지 관리</span>
                                <span className="text-label font-normal text-text-tertiary">
                                    {data.addressCount}곳
                                </span>
                                <span className="text-text-placeholder">
                                    <NextIcon />
                                </span>
                            </Link>
                            <div className="my-2 h-px bg-bg-muted" />
                            <LogoutButton
                                variant="row"
                                loginPath={LOGIN_PATH.CUSTOMER}
                                onLogout={clearCheckoutForm}
                            />
                        </div>
                    </>
                )}
            </main>
            <CustomerTabs active="my" />
            {editing && data && (
                <NicknameDialog
                    initialName={data.userName}
                    onClose={() => setEditing(false)}
                    onSaved={reload}
                />
            )}
        </>
    );
}
