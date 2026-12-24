import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../../_components/CustomerOnly";
import { EditAddressView } from "../_components/EditAddressView";

type Params = Promise<{ userAddressId: string }>;

/** 배송지 수정. "/my/addresses/{userAddressId}" 경로. */
export default function EditAddressPage({ params }: { params: Params }) {
    return (
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Params }) {
    const { userAddressId } = await params;
    return (
        <CustomerOnly>
            <EditAddressView
                key={userAddressId}
                userAddressId={Number(userAddressId)}
            />
        </CustomerOnly>
    );
}
