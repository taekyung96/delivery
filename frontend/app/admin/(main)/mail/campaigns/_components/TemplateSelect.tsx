import { FIELD_CLASS } from "@/components/common/TextField";
import type { MailTemplateSummary } from "@/types/adminMail";

/** 캠페인용 템플릿 고르기. */
export function TemplateSelect({
    templates,
    value,
    currentName,
    onChange,
}: {
    templates: MailTemplateSummary[];
    value: string;
    /** 고른 템플릿이 삭제돼 목록에 없을 때 보여 줄 이름. */
    currentName?: string;
    onChange: (templateCode: string) => void;
}) {
    return (
        <label className="flex flex-col gap-2">
            <span className="text-label font-medium text-text-secondary">
                템플릿
            </span>
            <select
                value={value}
                onChange={(event) => onChange(event.target.value)}
                className={`${FIELD_CLASS} border-border-default`}
            >
                <option value="" disabled>
                    골라 주세요
                </option>
                {value && !templates.some((t) => t.templateCode === value) && (
                    <option value={value}>{currentName}</option>
                )}
                {templates.map((template) => (
                    <option
                        key={template.templateCode}
                        value={template.templateCode}
                    >
                        {template.templateName}
                    </option>
                ))}
            </select>
        </label>
    );
}
