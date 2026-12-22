"use client";

import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import type { MailVariable } from "@/types/adminMail";

/** 기본 제공 말고 더할 수 있는 수. */
const MAX_ADDED = 20;
const STORE_LABEL = "가게 이름";
const RESERVED = ["이메일", "이름", "이유"];

/** 새 치환문자의 key. 서버와 같은 규칙: 가게 이름은 storeName, 나머지는 지운 번호를 다시 쓰지 않는 v1, v2… */
function nextKey(label: string, variables: MailVariable[], minNo: number) {
    if (
        label === STORE_LABEL &&
        !variables.some((v) => v.key === "storeName")
    ) {
        return "storeName";
    }
    const used = variables.map((v) => Number(/^v(\d+)$/.exec(v.key)?.[1] ?? 0));
    return `v${Math.max(minNo - 1, ...used) + 1}`;
}

interface VariablePanelProps {
    variables: MailVariable[];
    /** 저장된 템플릿이 다음에 쓸 번호. */
    nextNo: number;
    onChange: (variables: MailVariable[]) => void;
}

/** 캠페인용 템플릿의 치환문자 목록. 추가·삭제한다. */
export function VariablePanel({
    variables,
    nextNo,
    onChange,
}: VariablePanelProps) {
    const [adding, setAdding] = useState(false);
    // 이번 편집에서 지운 번호도 다시 쓰지 않는다
    const [usedNo, setUsedNo] = useState(nextNo);

    function handleAdd(input: Omit<MailVariable, "key" | "subjectAllowed">) {
        const key = nextKey(input.label, variables, usedNo);
        if (key !== "storeName") {
            setUsedNo(Number(key.slice(1)) + 1);
        }
        onChange([...variables, { ...input, key, subjectAllowed: true }]);
        setAdding(false);
    }

    return (
        <div className="flex flex-col gap-2">
            <span className="text-label font-medium text-text-secondary">
                이 템플릿의 치환문자
            </span>
            <ul className="flex flex-col gap-2">
                {variables.map((variable) => (
                    <li
                        key={variable.key}
                        className="flex min-h-15 items-center gap-2 rounded-md border border-border-default py-2 pr-2 pl-3"
                    >
                        <span className="min-w-0 flex-1">
                            <span className="flex flex-wrap items-center gap-2 text-body-sm">
                                <strong className="break-all">
                                    {variable.label}
                                </strong>
                                {variable.required && (
                                    <Badge variant="neutral">필수</Badge>
                                )}
                            </span>
                            <span className="block text-caption break-all text-text-tertiary">
                                {variable.key === "userName"
                                    ? `기본 제공 · 예: ${variable.sample}`
                                    : variable.required
                                      ? `예: ${variable.sample}`
                                      : `비어 있으면 "${variable.defaultValue}"`}
                            </span>
                        </span>
                        {variable.key !== "userName" && (
                            <button
                                type="button"
                                aria-label={`${variable.label} 지우기`}
                                onClick={() =>
                                    onChange(
                                        variables.filter(
                                            (v) => v.key !== variable.key,
                                        ),
                                    )
                                }
                                className="flex size-11 shrink-0 items-center justify-center rounded-md text-title-3 text-text-tertiary hover:bg-bg-muted"
                            >
                                ×
                            </button>
                        )}
                    </li>
                ))}
            </ul>
            <Button
                variant="outline"
                size="medium"
                disabled={variables.length > MAX_ADDED}
                onClick={() => setAdding(true)}
            >
                치환문자 추가
            </Button>
            <p className="text-caption text-text-tertiary">
                명단 엑셀의 열 이름으로 쓰여요. 이메일 열은 자동으로 들어가요.
            </p>
            {adding && (
                <AddVariableDialog
                    labels={variables.map((v) => v.label)}
                    onClose={() => setAdding(false)}
                    onAdd={handleAdd}
                />
            )}
        </div>
    );
}

function AddVariableDialog({
    labels,
    onClose,
    onAdd,
}: {
    labels: string[];
    onClose: () => void;
    onAdd: (input: Omit<MailVariable, "key" | "subjectAllowed">) => void;
}) {
    const [label, setLabel] = useState("");
    const [sample, setSample] = useState("");
    const [required, setRequired] = useState(true);
    const [fallback, setFallback] = useState("");
    const [error, setError] = useState<{ label?: string; fallback?: string }>(
        {},
    );

    function handleSubmit(event: React.FormEvent) {
        event.preventDefault();
        const name = label.trim();
        if (!name || labels.includes(name) || RESERVED.includes(name)) {
            setError({ label: "비우거나 이미 있는 이름은 쓸 수 없어요" });
            return;
        }
        if (!required && !fallback.trim()) {
            setError({ fallback: "비어 있을 때 넣을 글자를 입력해 주세요" });
            return;
        }
        onAdd({
            label: name,
            sample: sample.trim() || fallback.trim() || name,
            required,
            defaultValue: required ? null : fallback.trim(),
        });
    }

    return (
        <Dialog open onClose={onClose} title="치환문자 추가">
            <form className="flex flex-col gap-3" onSubmit={handleSubmit}>
                <TextField
                    label="이름"
                    maxLength={30}
                    value={label}
                    error={error.label}
                    onChange={(event) => setLabel(event.target.value)}
                />
                <TextField
                    label="예시 값 (미리보기에 써요)"
                    maxLength={100}
                    value={sample}
                    onChange={(event) => setSample(event.target.value)}
                />
                <label className="flex min-h-11 items-center gap-2 text-body-sm">
                    <input
                        type="checkbox"
                        checked={required}
                        onChange={(event) => setRequired(event.target.checked)}
                        className="size-5 accent-primary"
                    />
                    꼭 있어야 하는 값이에요
                </label>
                {!required && (
                    <TextField
                        label="비어 있을 때 넣을 글자"
                        maxLength={100}
                        value={fallback}
                        error={error.fallback}
                        onChange={(event) => setFallback(event.target.value)}
                    />
                )}
                <div className="flex justify-end gap-2">
                    <Button variant="outline" size="medium" onClick={onClose}>
                        취소
                    </Button>
                    <Button type="submit" size="medium">
                        추가
                    </Button>
                </div>
            </form>
        </Dialog>
    );
}
