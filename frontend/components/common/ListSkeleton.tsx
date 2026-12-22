import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";

/** 목록을 불러오는 동안 보여주는 줄 자리표시자. */
export function ListSkeleton({ label }: { label: string }) {
    return (
        <SkeletonGroup label={label} className="flex flex-col gap-3">
            {[0, 1, 2, 3, 4].map((row) => (
                <div
                    key={row}
                    className="flex items-center gap-3 rounded-xl border border-border-default p-4"
                >
                    <Skeleton shape="circle" className="size-10" />
                    <div className="flex min-w-0 flex-1 flex-col gap-2">
                        <Skeleton className="h-4 w-1/3" />
                        <Skeleton className="h-3 w-1/2" />
                    </div>
                    <Skeleton className="h-6 w-20 rounded-md" />
                </div>
            ))}
        </SkeletonGroup>
    );
}
