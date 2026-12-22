import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PageLoading } from "@/components/common/PageLoading";
import { PageBody } from "@/components/layout/PageBody";

/** 상세 화면의 불러오는 중·실패 상태. error가 있으면 실패다. */
export function DetailState({
    error,
    errorTitle,
    onRetry,
}: {
    error: string | null;
    errorTitle: string;
    onRetry: () => void;
}) {
    return (
        <PageBody>
            {error ? (
                <NoticeBox
                    variant="warn"
                    title={errorTitle}
                    description={error}
                    action={
                        <Button
                            variant="warning"
                            size="medium"
                            onClick={onRetry}
                        >
                            다시 시도
                        </Button>
                    }
                />
            ) : (
                <PageLoading message="불러오는 중이에요" />
            )}
        </PageBody>
    );
}
