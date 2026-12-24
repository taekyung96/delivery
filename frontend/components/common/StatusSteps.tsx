/** 진행 단계 1개. current: 진행 중, stopped: 거절·취소. */
export interface Step {
    label: string;
    state: "done" | "current" | "todo" | "stopped";
    /** 오른쪽 시각이나 "진행 중" */
    note?: string;
}

const CIRCLE_CLASS: Record<Step["state"], string> = {
    done: "bg-primary text-white",
    current: "border-2 border-primary",
    todo: "border-2 border-border-strong",
    stopped: "bg-text-tertiary text-white",
};

const STATE_LABEL: Record<Step["state"], string> = {
    done: "완료",
    current: "진행 중",
    todo: "대기",
    stopped: "중단",
};

/** 주문 진행 단계(디자인 시스템 StatusSteps). */
export function StatusSteps({ steps }: { steps: Step[] }) {
    return (
        <ol className="flex flex-col rounded-xl bg-bg-muted px-5 py-3">
            {steps.map((step) => (
                <li
                    key={step.label}
                    aria-current={step.state === "current" ? "step" : undefined}
                    className="flex h-10 items-center gap-3"
                >
                    <span
                        aria-hidden="true"
                        className={`flex size-5 shrink-0 items-center justify-center rounded-full text-micro font-bold ${CIRCLE_CLASS[step.state]}`}
                    >
                        {step.state === "done" && "✓"}
                        {step.state === "stopped" && "✕"}
                        {step.state === "current" && (
                            <span className="size-2 rounded-full bg-primary" />
                        )}
                    </span>
                    <span
                        className={`flex-1 text-body-sm ${step.state === "current" ? "font-bold" : step.state === "todo" ? "text-text-tertiary" : "text-text-secondary"}`}
                    >
                        {step.label}
                        <span className="sr-only">
                            {" "}
                            {STATE_LABEL[step.state]}
                        </span>
                    </span>
                    {step.note && (
                        <span
                            className={`text-caption ${step.state === "current" ? "font-medium text-primary" : "text-text-tertiary"}`}
                        >
                            {step.note}
                        </span>
                    )}
                </li>
            ))}
        </ol>
    );
}
