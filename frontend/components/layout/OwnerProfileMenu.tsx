"use client";

import Link from "next/link";
import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { Switch } from "@/components/common/Switch";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { ProfileMenu } from "@/components/layout/ProfileMenu";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

/**
 * 사장님 프로필 메뉴. 이름 아래에 영업 상태를 항상 보여주고, 메뉴에서 영업을 켜고 끈다.
 * 가게가 없으면 스위치 대신 가게 등록 링크를 보여준다.
 */
export function OwnerProfileMenu({ userName }: { userName: string }) {
    const { store, loading, setOpen } = useOwnerStore();

    if (loading) {
        return (
            <ProfileMenu
                userName={userName}
                status="사장님 계정"
                loginPath={LOGIN_PATH.OWNER}
            />
        );
    }

    return (
        <ProfileMenu
            userName={userName}
            status={
                store ? <StoreOpenStatus open={store.open} /> : "가게 등록 전"
            }
            loginPath={LOGIN_PATH.OWNER}
            storeOpen={store?.open}
        >
            {(close) =>
                store ? (
                    <div className="flex flex-col gap-1 px-3 py-2.5">
                        <div className="flex items-center justify-between gap-3 text-body-sm">
                            <StoreOpenStatus open={store.open} />
                            <Switch
                                checked={store.open}
                                onChange={setOpen}
                                label="영업 상태"
                            />
                        </div>
                        <p className="text-caption text-text-tertiary">
                            {store.open
                                ? "끄면 새 주문을 받지 않아요"
                                : "켜면 새 주문을 받아요"}
                        </p>
                    </div>
                ) : (
                    <Link
                        href="/owner/store"
                        onClick={close}
                        className="flex min-h-12 items-center rounded-md px-3 text-body-sm font-medium text-text-primary hover:bg-bg-muted"
                    >
                        가게 등록하기
                    </Link>
                )
            }
        </ProfileMenu>
    );
}
