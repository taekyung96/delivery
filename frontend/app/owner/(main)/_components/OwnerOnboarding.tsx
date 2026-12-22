import Link from "next/link";

interface OnboardingStep {
    title: string;
    done: boolean;
    doneText: string;
    todoText: string;
    href: string;
    actionLabel: string;
}

interface OwnerOnboardingProps {
    hasStore: boolean;
    hasMenu: boolean;
    open: boolean;
}

/** 첫 사용 안내: 가게 등록 → 메뉴 등록 → 영업 시작. 지금 할 단계에만 버튼을 둔다. */
export function OwnerOnboarding({
    hasStore,
    hasMenu,
    open,
}: OwnerOnboardingProps) {
    const steps: OnboardingStep[] = [
        {
            title: "가게 정보 등록",
            done: hasStore,
            doneText: "가게 이름·분류·주문 조건을 저장했어요",
            todoText: "가게 이름·분류·주문 조건을 저장해 주세요",
            href: "/owner/store",
            actionLabel: "가게 등록하기",
        },
        {
            title: "메뉴 등록",
            done: hasMenu,
            doneText: "메뉴를 등록했어요",
            todoText: "손님이 고를 메뉴를 한 개 이상 등록해 주세요",
            href: "/owner/menu",
            actionLabel: "메뉴 등록하기",
        },
        {
            title: "영업 시작",
            done: open,
            doneText: "영업 중이에요",
            todoText: "가게 관리에서 영업을 켜면 주문을 받을 수 있어요",
            href: "/owner/store",
            actionLabel: "가게 관리로 이동",
        },
    ];
    const doneCount = steps.filter((step) => step.done).length;
    const current = steps.findIndex((step) => !step.done);

    return (
        <section
            aria-labelledby="onboarding-title"
            className="flex max-w-140 flex-col gap-1 rounded-xl border border-border-default p-6"
        >
            <div className="flex items-center justify-between gap-3">
                <h2 id="onboarding-title" className="text-heading font-bold">
                    주문을 받으려면 {steps.length - doneCount}단계 남았어요
                </h2>
                <span className="shrink-0 text-label font-bold tabular-nums text-text-secondary">
                    {doneCount} / {steps.length}
                </span>
            </div>
            <div
                role="progressbar"
                aria-label="준비 진행"
                aria-valuenow={doneCount}
                aria-valuemin={0}
                aria-valuemax={steps.length}
                className="mt-2 mb-1 h-1.5 overflow-hidden rounded-full bg-bg-muted"
            >
                <div
                    className="h-full bg-primary"
                    style={{ width: `${(doneCount / steps.length) * 100}%` }}
                />
            </div>
            <ol>
                {steps.map((step, index) => (
                    <li
                        key={step.title}
                        aria-current={index === current ? "step" : undefined}
                        className="flex gap-4 border-b border-bg-muted py-4 last:border-b-0"
                    >
                        <span
                            aria-hidden="true"
                            className={`flex size-8 shrink-0 items-center justify-center rounded-full text-label font-bold ${
                                step.done
                                    ? "bg-success text-text-on-primary"
                                    : index === current
                                      ? "bg-primary text-text-on-primary"
                                      : "border-2 border-border-strong text-text-placeholder"
                            }`}
                        >
                            {step.done ? "✓" : index + 1}
                        </span>
                        <div className="flex flex-col items-start gap-0.5">
                            <strong
                                className={`text-body ${step.done ? "text-text-tertiary line-through" : ""}`}
                            >
                                {step.title}
                                {step.done && (
                                    <span className="sr-only"> (완료)</span>
                                )}
                            </strong>
                            <span
                                className={`text-label ${index === current ? "text-text-secondary" : "text-text-placeholder"}`}
                            >
                                {step.done ? step.doneText : step.todoText}
                            </span>
                            {index === current && (
                                <Link
                                    href={step.href}
                                    className="mt-2 inline-flex h-12 items-center rounded-md bg-primary px-4 text-body-sm font-bold text-text-on-primary"
                                >
                                    {step.actionLabel}
                                </Link>
                            )}
                        </div>
                    </li>
                ))}
            </ol>
        </section>
    );
}
