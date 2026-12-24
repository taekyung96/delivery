import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../../_components/CustomerOnly";
import { NewAddressView } from "../_components/NewAddressView";

type SearchParams = Promise<{ from?: string | string[] }>;

/** 새 배송지. "/my/addresses/new" 경로. 주문서에서 오면 `?from=checkout`이 붙는다. */
export default function NewAddressPage({
    searchParams,
}: {
    searchParams: SearchParams;
}) {
    return (
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route searchParams={searchParams} />
        </Suspense>
    );
}

async function Route({ searchParams }: { searchParams: SearchParams }) {
    const { from } = await searchParams;
    return (
        <CustomerOnly>
            <NewAddressView fromCheckout={from === "checkout"} />
        </CustomerOnly>
    );
}
