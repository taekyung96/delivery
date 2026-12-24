import { CustomerOnly } from "../../_components/CustomerOnly";
import { AddressListView } from "./_components/AddressListView";

/** 배송지 관리. "/my/addresses" 경로. */
export default function AddressesPage() {
    return (
        <CustomerOnly>
            <AddressListView />
        </CustomerOnly>
    );
}
