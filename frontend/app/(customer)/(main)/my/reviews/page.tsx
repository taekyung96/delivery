import { CustomerOnly } from "../../_components/CustomerOnly";
import { MyReviewsView } from "./_components/MyReviewsView";

/** 내가 쓴 리뷰. "/my/reviews" 경로. */
export default function MyReviewsPage() {
    return (
        <CustomerOnly>
            <MyReviewsView tab="written" />
        </CustomerOnly>
    );
}
