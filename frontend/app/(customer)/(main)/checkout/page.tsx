import { CustomerOnly } from "../_components/CustomerOnly";
import { CheckoutView } from "./_components/CheckoutView";

/** 주문서. "/checkout" 경로. */
export default function CheckoutPage() {
    return (
        <CustomerOnly>
            <CheckoutView />
        </CustomerOnly>
    );
}
