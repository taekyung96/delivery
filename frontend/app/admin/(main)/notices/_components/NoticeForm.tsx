"use client";

import { useRouter } from "next/navigation";
import {
    useEffect,
    useId,
    useMemo,
    useRef,
    useState,
    type FormEvent,
} from "react";
import { AttachmentList } from "@/components/common/AttachmentList";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { Dialog } from "@/components/common/Dialog";
import {
    NoticeActions,
    NoticeContent,
} from "@/components/common/NoticeContent";
import {
    PhotoHint,
    PhotoPickButton,
} from "@/components/common/PhotoPickButton";
import { PictureFrame } from "@/components/common/PictureFrame";
import { RichTextEditor } from "@/components/common/RichTextEditor";
import { SegmentedControl } from "@/components/common/SegmentedControl";
import { Switch } from "@/components/common/Switch";
import { TextField } from "@/components/common/TextField";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { UnsavedGuard } from "@/components/common/UnsavedGuard";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import {
    PHOTO_FAILED_MESSAGE,
    saveWithPhoto,
    usePhotoUpload,
} from "@/hooks/usePhotoUpload";
import { ApiError, messageOf } from "@/lib/api/client";
import {
    createNotice,
    deleteNotice,
    removeNoticeImage,
    updateNotice,
    uploadNoticeImage,
} from "@/lib/api/notice";
import {
    NOTICE_AUDIENCE_LABEL,
    NOTICE_TYPE_LABEL,
} from "@/lib/constants/notice";
import {
    formatSeoulDate,
    fromSeoulInput,
    toSeoulInput,
} from "@/lib/utils/seoulTime";
import type { NoticeAdminDetail } from "@/types/notice";
import { NoticeFilesField, useNoticeFiles } from "./NoticeFiles";

const LIST_PATH = "/admin/notices";
/** 서버 검증과 같은 길이. */
const TITLE_MAX = 100;
const BODY_MAX = 20000;

const TYPE_OPTIONS = (["NOTICE", "EVENT"] as const).map((value) => ({
    value,
    label: NOTICE_TYPE_LABEL[value],
}));
const AUDIENCE_OPTIONS = (["OWNER", "CUSTOMER", "ALL"] as const).map(
    (value) => ({ value, label: NOTICE_AUDIENCE_LABEL[value] }),
);

type Field = "title" | "startsAt" | "endsAt" | "body";
type FieldErrors = Partial<Record<Field, string>>;

interface NoticeFormProps {
    /** null이면 새 공지. */
    notice: NoticeAdminDetail | null;
    /** 새 공지를 저장한 뒤. */
    onSaved?: () => void;
    /** 다른 운영자가 먼저 고쳤을 때 다시 불러온다. */
    onReload?: () => void;
}

/** 공지 작성·수정 폼과 미리보기. 1024px 미만에서는 미리보기를 창으로 연다. */
export function NoticeForm({
    notice: initialNotice,
    onSaved,
    onReload,
}: NoticeFormProps) {
    // 저장은 됐는데 첨부파일이 실패하면 이 화면에 남아 저장된 공지를 이어서 고친다
    const [notice, setNotice] = useState(initialNotice);
    const files = useNoticeFiles(initialNotice?.files ?? []);
    // 새 공지를 저장한 채 화면을 떠나면 다음 작성은 빈 폼으로 시작한다
    const savedNewRef = useRef(false);
    const onSavedRef = useRef(onSaved);
    useEffect(() => {
        onSavedRef.current = onSaved;
    });
    useEffect(
        () => () => {
            if (savedNewRef.current) {
                savedNewRef.current = false;
                onSavedRef.current?.();
            }
        },
        [],
    );
    const router = useRouter();
    const { showToast } = useToast();
    // 모바일은 아래에 저장 바가 고정돼 있어 토스트를 그 위로 띄운다
    useToastBottomOffset(true);
    const formId = useId();
    const [noticeType, setNoticeType] = useState(
        notice?.noticeType ?? "NOTICE",
    );
    const [audience, setAudience] = useState(notice?.noticeAudience ?? "OWNER");
    const [title, setTitle] = useState(notice?.noticeTitle ?? "");
    const [startsAt, setStartsAt] = useState(
        notice ? toSeoulInput(notice.startsAt) : "",
    );
    const [endsAt, setEndsAt] = useState(
        notice ? toSeoulInput(notice.endsAt) : "",
    );
    const [popup, setPopup] = useState(notice?.popup ?? true);
    const [important, setImportant] = useState(notice?.important ?? false);
    const [bodyHtml, setBodyHtml] = useState(notice?.bodyHtml ?? "");
    // 편집기가 처음 만든 HTML — 고쳤는지는 이 값과 비교한다
    const [initialBody, setInitialBody] = useState<string | null>(null);
    const [imageUrl, setImageUrl] = useState(notice?.imageUrl ?? null);
    const [errors, setErrors] = useState<FieldErrors>({});
    const [previewOpen, setPreviewOpen] = useState(false);
    const [deleteOpen, setDeleteOpen] = useState(false);
    const saveAction = useAsyncAction();
    const removeAction = useAsyncAction();

    const photo = usePhotoUpload(
        notice
            ? (file: File) => uploadNoticeImage(notice.noticeId, file)
            : null,
        (result) => setImageUrl(result.imageUrl),
    );
    const shownImage = photo.previewUrl ?? imageUrl;

    const dirty =
        files.dirty ||
        photo.file !== null ||
        title !== (notice?.noticeTitle ?? "") ||
        noticeType !== (notice?.noticeType ?? "NOTICE") ||
        audience !== (notice?.noticeAudience ?? "OWNER") ||
        startsAt !== (notice ? toSeoulInput(notice.startsAt) : "") ||
        endsAt !== (notice ? toSeoulInput(notice.endsAt) : "") ||
        popup !== (notice?.popup ?? true) ||
        important !== (notice?.important ?? false) ||
        (initialBody !== null && bodyHtml !== initialBody);

    function validate(): FieldErrors {
        const next: FieldErrors = {};
        if (!title.trim()) {
            next.title = "제목을 입력해 주세요";
        }
        if (!startsAt) {
            next.startsAt = "시작 일시를 골라 주세요";
        }
        if (!endsAt) {
            next.endsAt = "끝 일시를 골라 주세요";
        } else if (startsAt && endsAt <= startsAt) {
            next.endsAt = "끝은 시작보다 뒤여야 해요";
        }
        const text = new DOMParser().parseFromString(bodyHtml, "text/html").body
            .textContent;
        if (!text?.trim()) {
            next.body = "내용을 입력해 주세요";
        } else if (bodyHtml.length > BODY_MAX) {
            next.body = "내용이 너무 길어요";
        }
        return next;
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const next = validate();
        setErrors(next);
        const first = Object.keys(next)[0];
        if (first) {
            event.currentTarget
                .querySelector<HTMLElement>(
                    `[data-field="${first}"] :is(input, [role="textbox"])`,
                )
                ?.focus();
            return;
        }
        const request = {
            noticeType,
            noticeAudience: audience,
            noticeTitle: title.trim(),
            bodyHtml,
            startsAt: fromSeoulInput(startsAt),
            endsAt: fromSeoulInput(endsAt),
            popup,
            important,
            version: notice?.version,
        };
        try {
            const outcome = await saveAction.run(async () => {
                const result = await saveWithPhoto(
                    () =>
                        notice
                            ? updateNotice(notice.noticeId, request)
                            : createNotice(request),
                    photo.file,
                    (saved, file) => uploadNoticeImage(saved.noticeId, file),
                );
                return {
                    ...result,
                    filesSaved: await files.commit(result.saved.noticeId),
                };
            });
            if (!outcome) {
                return;
            }
            const { saved, photoFailed, filesSaved } = outcome;
            if (!filesSaved) {
                savedNewRef.current = initialNotice === null;
                setNotice(saved);
                setInitialBody(bodyHtml);
                if (!photoFailed) {
                    photo.clear();
                    setImageUrl(saved.imageUrl);
                }
                showToast({
                    variant: "error",
                    message: photoFailed
                        ? PHOTO_FAILED_MESSAGE
                        : "공지는 저장했지만 첨부파일 일부를 반영하지 못했어요",
                });
                return;
            }
            showToast(
                photoFailed
                    ? { variant: "error", message: PHOTO_FAILED_MESSAGE }
                    : { variant: "success", message: "공지를 저장했어요" },
            );
            savedNewRef.current = false;
            onSaved?.();
            // 사진만 실패하면 방금 저장한 공지의 수정 화면에서 다시 고르게 한다
            if (photoFailed) {
                router.replace(`${LIST_PATH}/${saved.noticeId}`);
            } else {
                router.push(LIST_PATH);
            }
        } catch (err) {
            const changed =
                err instanceof ApiError && err.code === "NOTICE_CHANGED";
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
                action:
                    changed && onReload
                        ? { label: "다시 불러오기", onClick: onReload }
                        : undefined,
            });
        }
    }

    function handleRemoveImage(noticeId: number) {
        removeAction
            .run(() => removeNoticeImage(noticeId))
            .then((result) => result && setImageUrl(result.imageUrl))
            .catch((err: unknown) =>
                showToast({
                    variant: "error",
                    message: messageOf(err, "사진을 빼지 못했어요"),
                }),
            );
    }

    const pageTitle = notice ? "공지 수정" : "새 공지";
    const previewAction = useMemo(
        () => (
            <button
                type="button"
                onClick={() => setPreviewOpen(true)}
                className="flex h-11 shrink-0 items-center px-3 text-label font-bold text-primary"
            >
                미리보기
            </button>
        ),
        [],
    );
    useMobileTopBar({
        backHref: LIST_PATH,
        title: pageTitle,
        action: previewAction,
    });

    const preview = (
        <>
            <p className="text-caption text-text-tertiary">
                사장님이 로그인하면 이렇게 보여요.
            </p>
            <div className="rounded-lg bg-text-placeholder p-6">
                {/* 모양만 보여 주는 버튼이라 누를 수 없게 한다 */}
                <div
                    inert
                    className="flex flex-col gap-4 rounded-2xl bg-white p-5"
                >
                    <NoticeContent
                        noticeType={noticeType}
                        important={important}
                        date={formatSeoulDate(
                            startsAt
                                ? fromSeoulInput(startsAt)
                                : new Date().toISOString(),
                        )}
                        title={title.trim() || "제목"}
                        bodyHtml={bodyHtml}
                        imageUrl={shownImage}
                        attachments={<AttachmentList files={files.shown} />}
                    />
                    <NoticeActions />
                </div>
            </div>
        </>
    );

    return (
        <>
            <PageHeader
                title={pageTitle}
                actions={
                    <span className="lg:hidden">
                        <Button
                            variant="outline"
                            size="medium"
                            onClick={() => setPreviewOpen(true)}
                        >
                            미리보기
                        </Button>
                    </span>
                }
            />
            <PageBody>
                <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
                    <form
                        id={formId}
                        onSubmit={handleSubmit}
                        noValidate
                        className="flex min-w-0 flex-col gap-4 md:rounded-xl md:border md:border-border-default md:p-5"
                    >
                        <SegmentedControl
                            label="종류"
                            options={TYPE_OPTIONS}
                            value={noticeType}
                            onChange={setNoticeType}
                        />
                        <div data-field="title">
                            <TextField
                                label="제목"
                                value={title}
                                maxLength={TITLE_MAX}
                                error={errors.title}
                                onChange={(event) =>
                                    setTitle(event.target.value)
                                }
                            />
                        </div>
                        <div className="flex flex-col gap-2">
                            <SegmentedControl
                                label="누구에게 보여줄까요?"
                                options={AUDIENCE_OPTIONS}
                                value={audience}
                                onChange={setAudience}
                            />
                            {audience !== "OWNER" && (
                                <p
                                    role="status"
                                    className="text-caption text-text-tertiary"
                                >
                                    손님 화면에는 아직 보이지 않아요
                                </p>
                            )}
                        </div>
                        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                            <div data-field="startsAt" className="min-w-0">
                                <TextField
                                    label="시작"
                                    type="datetime-local"
                                    className="w-full lg:px-3! lg:text-label!"
                                    value={startsAt}
                                    error={errors.startsAt}
                                    onChange={(event) =>
                                        setStartsAt(event.target.value)
                                    }
                                />
                            </div>
                            <div data-field="endsAt" className="min-w-0">
                                <TextField
                                    label="끝"
                                    type="datetime-local"
                                    className="w-full lg:px-3! lg:text-label!"
                                    value={endsAt}
                                    error={errors.endsAt}
                                    onChange={(event) =>
                                        setEndsAt(event.target.value)
                                    }
                                />
                            </div>
                        </div>
                        <div data-field="body" className="flex flex-col gap-2">
                            <RichTextEditor
                                basic
                                label="내용"
                                initialHtml={notice?.bodyHtml ?? ""}
                                onChange={(html) => {
                                    setBodyHtml(html);
                                    setInitialBody((prev) => prev ?? html);
                                }}
                            />
                            {errors.body && (
                                <p
                                    role="alert"
                                    className="text-caption text-danger-text"
                                >
                                    {errors.body}
                                </p>
                            )}
                        </div>
                        <div className="flex flex-col gap-2">
                            <span className="text-label font-medium text-text-secondary">
                                사진 (선택)
                            </span>
                            {shownImage && (
                                <PictureFrame
                                    src={shownImage}
                                    alt="공지 사진"
                                    placeholderLabel="사진을 불러오지 못했어요"
                                    className="max-w-60"
                                />
                            )}
                            <div className="relative flex flex-wrap items-center gap-3">
                                <PhotoPickButton
                                    id={`${formId}-photo`}
                                    label="사진 고르기"
                                    onPick={photo.pick}
                                    pending={photo.pending}
                                    disabled={saveAction.pending}
                                />
                                {notice && imageUrl && (
                                    <button
                                        type="button"
                                        disabled={removeAction.pending}
                                        onClick={() =>
                                            handleRemoveImage(notice.noticeId)
                                        }
                                        className="min-h-11 px-2 text-label font-bold text-danger-text disabled:opacity-50"
                                    >
                                        사진 빼기
                                    </button>
                                )}
                                <PhotoHint waiting={photo.file !== null} />
                            </div>
                            {photo.error && (
                                <p
                                    role="alert"
                                    className="text-caption text-danger-text"
                                >
                                    {photo.error}
                                </p>
                            )}
                        </div>
                        <NoticeFilesField
                            files={files}
                            disabled={saveAction.pending}
                        />
                        {(
                            [
                                [
                                    "로그인하면 모달로 띄우기",
                                    "끄면 공지·이벤트 목록에만 보여요",
                                    popup,
                                    setPopup,
                                ],
                                [
                                    "중요 공지",
                                    "다른 공지보다 먼저 보여요",
                                    important,
                                    setImportant,
                                ],
                            ] as const
                        ).map(([label, hint, checked, onChange]) => (
                            <div
                                key={label}
                                className="flex min-h-12 items-center justify-between gap-3"
                            >
                                <span className="flex min-w-0 flex-col">
                                    <span className="text-body-sm font-medium text-text-primary">
                                        {label}
                                    </span>
                                    <span className="text-caption text-text-tertiary">
                                        {hint}
                                    </span>
                                </span>
                                <Switch
                                    label={label}
                                    checked={checked}
                                    onChange={onChange}
                                />
                            </div>
                        ))}
                        <div className="flex items-center justify-center gap-2 md:justify-between">
                            {notice && (
                                <button
                                    type="button"
                                    onClick={() => setDeleteOpen(true)}
                                    className="min-h-11 px-2 text-label font-bold text-danger-text"
                                >
                                    삭제
                                </button>
                            )}
                            <div className="hidden gap-2 md:ml-auto md:flex">
                                <Button
                                    variant="secondary"
                                    size="medium"
                                    data-leave
                                    onClick={() => router.push(LIST_PATH)}
                                >
                                    취소
                                </Button>
                                <Button
                                    type="submit"
                                    size="medium"
                                    loading={saveAction.pending}
                                >
                                    저장
                                </Button>
                            </div>
                        </div>
                    </form>
                    <section
                        aria-label="미리보기"
                        className="hidden min-w-0 flex-col gap-3 rounded-xl border border-border-default p-5 lg:flex"
                    >
                        <h2 className="text-subheading font-bold">미리보기</h2>
                        {preview}
                    </section>
                </div>
            </PageBody>
            <div className="sticky bottom-0 border-t border-border-default bg-white px-4 pt-3 pb-6 md:hidden">
                <Button
                    type="submit"
                    form={formId}
                    className="w-full"
                    loading={saveAction.pending}
                >
                    저장
                </Button>
            </div>
            <Dialog
                open={previewOpen}
                onClose={() => setPreviewOpen(false)}
                title="미리보기"
            >
                {preview}
                <Button
                    variant="secondary"
                    size="medium"
                    className="shrink-0"
                    onClick={() => setPreviewOpen(false)}
                >
                    미리보기 닫기
                </Button>
            </Dialog>
            {notice && (
                <ConfirmDialog
                    open={deleteOpen}
                    onClose={() => setDeleteOpen(false)}
                    title="이 공지를 지울까요?"
                    confirmLabel="삭제"
                    errorMessage="지우지 못했어요"
                    onConfirm={async () => {
                        await deleteNotice(notice.noticeId);
                        setDeleteOpen(false);
                        showToast({
                            variant: "success",
                            message: "공지를 지웠어요",
                        });
                        router.push(LIST_PATH);
                    }}
                >
                    <p className="text-body-sm text-text-secondary">
                        지우면 사장님 화면에서도 바로 사라져요.
                    </p>
                </ConfirmDialog>
            )}
            <UnsavedGuard dirty={dirty} />
        </>
    );
}
