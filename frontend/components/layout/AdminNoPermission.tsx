import Link from "next/link";
import { LINK_BUTTON_CLASS } from "@/components/common/Button";
import { LockIcon } from "@/components/common/LockIcon";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";

/** 권한이 없는 메뉴에 들어왔을 때의 화면 (시안 AdminNoPermission). */
export function AdminNoPermission({ title }: { title: string }) {
    return (
        <>
            <PageHeader title={title} />
            <PageBody>
                <div className="flex flex-1 flex-col items-center gap-3 py-10 text-center md:pt-28">
                    <span className="flex size-14 items-center justify-center rounded-full bg-bg-muted text-text-tertiary">
                        <LockIcon size={24} />
                    </span>
                    <p className="text-title-3 font-bold text-text-primary">
                        이 메뉴를 쓸 권한이 없어요
                    </p>
                    <p className="text-label break-keep text-text-secondary">
                        필요하면 마스터 운영자에게 권한을 요청해 주세요.
                    </p>
                    <Link href="/admin" className={`${LINK_BUTTON_CLASS} mt-2`}>
                        첫 화면으로 가기
                    </Link>
                </div>
            </PageBody>
        </>
    );
}
