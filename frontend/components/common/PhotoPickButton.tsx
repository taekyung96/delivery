import { Spinner } from "@/components/common/Spinner";

interface PhotoPickButtonProps {
    id: string;
    onPick: (file: File) => void;
    /** 올리는 중이면 스피너를 보여 주고 잠근다. */
    pending: boolean;
    disabled?: boolean;
    label?: string;
}

/** 사진 파일을 고르는 버튼 (jpg·png·webp). `usePhotoUpload`와 함께 쓴다. */
export function PhotoPickButton({
    id,
    onPick,
    pending,
    disabled = false,
    label = "사진 바꾸기",
}: PhotoPickButtonProps) {
    const locked = pending || disabled;
    return (
        <>
            <input
                id={id}
                type="file"
                accept="image/jpeg,image/png,image/webp"
                className="peer sr-only"
                disabled={locked}
                onChange={(event) => {
                    const file = event.target.files?.[0];
                    // 같은 파일을 다시 골라도 onChange가 또 일어나도록 매번 비워 둔다
                    event.target.value = "";
                    if (file) {
                        onPick(file);
                    }
                }}
            />
            <label
                htmlFor={id}
                aria-disabled={locked}
                className="inline-flex h-11 compact:h-10 shrink-0 cursor-pointer items-center justify-center gap-2 rounded-md border border-border-strong bg-white px-4 text-label font-bold text-text-primary peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary aria-disabled:pointer-events-none aria-disabled:opacity-50"
            >
                {pending && <Spinner size="sm" />}
                {label}
            </label>
        </>
    );
}

/** 사진 버튼 옆 안내 문구. waiting이면 고른 사진이 저장을 기다리는 중이다. */
export function PhotoHint({ waiting }: { waiting: boolean }) {
    return (
        <span className="text-caption text-text-tertiary">
            {waiting ? "저장하면 함께 올라가요" : "jpg · png · webp, 5MB 이하"}
        </span>
    );
}
