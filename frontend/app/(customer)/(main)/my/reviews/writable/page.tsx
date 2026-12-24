import { CustomerOnly } from "../../../_components/CustomerOnly";
import { MyReviewsView } from "../_components/MyReviewsView";

/** 쓸 수 있는 리뷰. "/my/reviews/writable" 경로. */
export default function WritableReviewsPage() {
    return (
        <CustomerOnly>
            <MyReviewsView tab="writable" />
        </CustomerOnly>
    );
}
