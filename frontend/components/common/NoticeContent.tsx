import type { ReactNode } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { PictureFrame } from "@/components/common/PictureFrame";
import { NOTICE_TYPE_LABEL } from "@/lib/constants/notice";
import type { NoticeType } from "@/types/notice";

/** 공지 본문(서버가 정화한 HTML 또는 편집기가 만든 HTML)의 글 모양. */
const BODY_CLASS =
    "text-body-sm leading-6 break-words text-text-button-secondary [&_a]:text-primary [&_a]:underline [&_h2]:mb-4 [&_h2]:text-subheading [&_h2]:font-bold [&_ol]:mb-4 [&_ol]:list-decimal [&_ol]:pl-6 [&_p]:mb-4 [&_p]:min-h-6 [&_ul]:mb-4 [&_ul]:list-disc [&_ul]:pl-6 [&_li_p]:mb-0 [&>:last-child]:mb-0";

/** 목록·본문 위의 종류 배지. 중요 공지는 종류 대신 "중요 공지"다. */
export function NoticeBadge({
    noticeType,
    important,
}: {
    noticeType: NoticeType;
    important: boolean;
}) {
    return (
        <Badge variant={important ? "primary" : "neutral"}>
            {important ? "중요 공지" : NOTICE_TYPE_LABEL[noticeType]}
        </Badge>
    );
}

interface NoticeContentProps {
    noticeType: NoticeType;
    important: boolean;
    ended?: boolean;
    /** "yyyy-MM-dd" */
    date: string;
    title: string;
    /** 서버가 정화한 HTML 또는 편집기(RichTextEditor)가 만든 HTML만 넣는다. */
    bodyHtml: string;
    imageUrl?: string | null;
    /** 배지 줄 오른쪽(모달의 넘기기 버튼). */
    aside?: ReactNode;
    /** 본문 아래 첨부파일 목록. */
    attachments?: ReactNode;
}

/** 공지 1건의 내용. 모달·목록·미리보기가 같이 쓴다. */
export function NoticeContent({
    noticeType,
    important,
    ended,
    date,
    title,
    bodyHtml,
    imageUrl,
    aside,
    attachments,
}: NoticeContentProps) {
    return (
        <div className="flex min-w-0 flex-col gap-4">
            <div className="flex items-center gap-2">
                <NoticeBadge noticeType={noticeType} important={important} />
                {ended && <Badge variant="neutral">종료</Badge>}
                <span className="flex-1 text-caption text-text-tertiary tabular-nums">
                    {date}
                </span>
                {aside}
            </div>
            {imageUrl && (
                <PictureFrame
                    src={imageUrl}
                    alt={`${title} 사진`}
                    placeholderLabel="사진을 불러오지 못했어요"
                    className="aspect-auto! h-50 shrink-0 rounded-lg!"
                />
            )}
            <h2 className="text-title-3 font-bold break-words text-text-primary">
                {title}
            </h2>
            <div
                className={BODY_CLASS}
                dangerouslySetInnerHTML={{ __html: bodyHtml }}
            />
            {attachments}
        </div>
    );
}

/** 모달 아래 버튼 줄. 모바일은 "닫기"가 위, 태블릿·PC는 오른쪽이다. */
export function NoticeActions({
    onHideToday,
    onClose,
}: {
    onHideToday?: () => void;
    onClose?: () => void;
}) {
    return (
        <div className="flex flex-col-reverse gap-1 md:flex-row md:items-center md:justify-between">
            <button
                type="button"
                onClick={onHideToday}
                className="min-h-11 text-label font-bold text-text-secondary"
            >
                오늘 하루 보지 않기
            </button>
            <Button
                size="medium"
                className="w-full md:w-auto md:min-w-30"
                onClick={onClose}
            >
                닫기
            </Button>
        </div>
    );
}
