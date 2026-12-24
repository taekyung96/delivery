"use client";

import { useRouter } from "next/navigation";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { useLoad } from "@/hooks/useLoad";
import { changeAddress, fetchAddress } from "@/lib/api/my";
import { AddressForm } from "./AddressForm";

const LIST_PATH = "/my/addresses";

/** 저장한 배송지를 고친다. */
export function EditAddressView({ userAddressId }: { userAddressId: number }) {
    const router = useRouter();
    const { data, loadCount, error, notFound, reload } = useLoad(
        `my-address-${userAddressId}`,
        () => fetchAddress(userAddressId),
        "배송지를 불러오지 못했어요",
    );

    if (error) {
        return (
            <LoadError
                onRetry={reload}
                notFound={
                    notFound && {
                        title: "배송지를 찾을 수 없어요",
                        description: "이미 지운 배송지일 수 있어요",
                        href: LIST_PATH,
                        linkLabel: "배송지 관리로",
                    }
                }
            />
        );
    }
    if (!data) {
        return <PageLoading message="불러오는 중이에요" />;
    }
    return (
        <AddressForm
            key={loadCount}
            title="배송지 수정"
            backHref={LIST_PATH}
            initial={data}
            onSubmit={async (input) => {
                await changeAddress(userAddressId, input);
                router.replace(LIST_PATH);
            }}
        />
    );
}
