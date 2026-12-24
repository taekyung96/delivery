"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { RATINGS, StarIcon } from "@/components/common/Stars";
import { TextAreaField } from "@/components/common/TextAreaField";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";
import type { ReviewInput, ReviewOrder } from "@/types/review";
import { ReviewOrderInfo } from "./ReviewOrderInfo";

const MIN_LENGTH = 10;
const MAX_LENGTH = 500;

/** 별점과 내용 입력. 쓰기와 수정이 함께 쓴다. */
export function ReviewForm({
    title,
    backHref,
    submitLabel,
    order,
    userName,
    initial,
    onSubmit,
}: {
    title: string;
    backHref: string;
    submitLabel: string;
    order: Omit<ReviewOrder, "orderNo">;
    /** 리뷰에 보일 내 닉네임 */
    userName: string;
    initial?: ReviewInput;
    onSubmit: (input: ReviewInput) => Promise<void>;
}) {
    const [rating, setRating] = useState(initial?.rating ?? 0);
    const [content, setContent] = useState(initial?.content ?? "");
    const [errors, setErrors] = useState<{ rating?: string; content?: string }>(
        {},
    );
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    // 서버처럼 이모지도 1자로 센다
    const length = [...content.trim()].length;

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const invalid = {
            rating: rating ? undefined : "별점을 골라 주세요",
            content:
                length >= MIN_LENGTH && length <= MAX_LENGTH
                    ? undefined
                    : `${MIN_LENGTH}~${MAX_LENGTH}자로 적어 주세요`,
        };
        setErrors(invalid);
        if (invalid.rating || invalid.content) {
            document
                .getElementById(invalid.rating ? "rating-1" : "review-content")
                ?.focus();
            return;
        }
        try {
            await run(() => onSubmit({ rating, content: content.trim() }));
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "리뷰를 저장하지 못했어요"),
            });
        }
    }

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title={title} backHref={backHref} />
            <form
                noValidate
                onSubmit={handleSubmit}
                className="flex flex-1 flex-col"
            >
                <div className="flex flex-col gap-5 px-6 pt-2 pb-6">
                    <ReviewOrderInfo order={order} showDate />
                    <fieldset className="flex flex-col items-center pb-3">
                        <legend className="mx-auto py-3 text-heading font-bold">
                            음식은 어떠셨어요?
                        </legend>
                        <div className="flex gap-1">
                            {RATINGS.map((value) => (
                                <label
                                    key={value}
                                    className="flex size-12 cursor-pointer items-center justify-center rounded-md has-focus-visible:outline-2 has-focus-visible:outline-primary"
                                >
                                    <input
                                        id={`rating-${value}`}
                                        type="radio"
                                        name="rating"
                                        aria-label={`${value}점`}
                                        aria-describedby={
                                            errors.rating
                                                ? "rating-error"
                                                : undefined
                                        }
                                        checked={rating === value}
                                        onChange={() => {
                                            setRating(value);
                                            setErrors({
                                                ...errors,
                                                rating: undefined,
                                            });
                                        }}
                                        className="sr-only"
                                    />
                                    <StarIcon
                                        filled={value <= rating}
                                        className="size-10"
                                    />
                                </label>
                            ))}
                        </div>
                        {errors.rating && (
                            <p
                                id="rating-error"
                                role="alert"
                                className="pt-2 text-caption text-danger-text"
                            >
                                {errors.rating}
                            </p>
                        )}
                    </fieldset>
                    <div className="flex flex-col gap-2">
                        <TextAreaField
                            id="review-content"
                            label="내용"
                            rows={6}
                            value={content}
                            error={errors.content}
                            onChange={(event) => {
                                setContent(event.target.value);
                                setErrors({ ...errors, content: undefined });
                            }}
                        />
                        <p className="flex justify-between text-caption text-text-tertiary">
                            <span>{MIN_LENGTH}자 이상 적어 주세요</span>
                            <span>
                                {length}/{MAX_LENGTH}
                            </span>
                        </p>
                    </div>
                    <p className="text-caption text-text-tertiary">
                        닉네임 ‘{userName}’(으)로 누구나 볼 수 있어요.
                    </p>
                </div>
                <BottomBar>
                    <Button type="submit" loading={pending}>
                        {submitLabel}
                    </Button>
                </BottomBar>
            </form>
        </main>
    );
}
