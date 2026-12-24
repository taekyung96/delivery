import { CustomerOnly } from "../../_components/CustomerOnly";
import { WithdrawView } from "./_components/WithdrawView";

/** 회원 탈퇴. "/my/withdraw" 경로. */
export default function WithdrawPage() {
    return (
        <CustomerOnly>
            <WithdrawView />
        </CustomerOnly>
    );
}
