import { CustomerOnly } from "../_components/CustomerOnly";
import { OrderHistoryView } from "./_components/OrderHistoryView";

/** 주문 내역. "/orders" 경로. */
export default function OrdersPage() {
    return (
        <CustomerOnly>
            <OrderHistoryView />
        </CustomerOnly>
    );
}
