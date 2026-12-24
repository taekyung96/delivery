import { CustomerOnly } from "../../_components/CustomerOnly";
import { PaymentFail } from "./_components/PaymentFail";

/** 결제창에서 실패·취소하고 돌아오는 화면. "/payments/fail" 경로. */
export default function PaymentFailPage() {
    return (
        <CustomerOnly>
            <PaymentFail />
        </CustomerOnly>
    );
}
