import { CustomerOnly } from "../_components/CustomerOnly";
import { MyPageView } from "./_components/MyPageView";

/** 내 정보. "/my" 경로. */
export default function MyPage() {
    return (
        <CustomerOnly>
            <MyPageView />
        </CustomerOnly>
    );
}
