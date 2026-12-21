import { Spinner } from "@/components/common/Spinner";

interface PageLoadingProps {
    /** 스피너 아래 안내 문구. 스크린리더도 이 문구를 읽는다. */
    message: string;
}

/**
 * 화면·영역을 불러오는 동안 쓰는 공용 로딩 표시. 놓인 영역을 꽉 채우고 그 가운데에 큰 파란 스피너와 문구를 둔다.
 * 버튼 안의 작은 스피너는 `Button`의 `loading`을 쓴다.
 */
export function PageLoading({ message }: PageLoadingProps) {
    return (
        <div
            role="status"
            className="flex min-h-60 flex-1 flex-col items-center justify-center gap-4 p-6"
        >
            <Spinner size="lg" tone="primary" />
            <p className="text-body-sm text-text-secondary">{message}</p>
        </div>
    );
}
