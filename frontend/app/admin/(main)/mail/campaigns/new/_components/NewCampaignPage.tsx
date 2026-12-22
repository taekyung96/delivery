"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { createCampaign, fetchMailTemplates } from "@/lib/api/adminMail";
import { messageOf } from "@/lib/api/client";
import { MailDetailFrame } from "../../../_components/MailDetailFrame";
import { TemplateSelect } from "../../_components/TemplateSelect";

const BACK = { href: "/admin/mail/campaigns", label: "캠페인 목록으로" };

/** 이름과 템플릿을 고르면 작성 중 캠페인을 만들고 작성 화면으로 간다. */
export function NewCampaignPage() {
    const router = useRouter();
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();
    const { data, error } = useLoad(
        "",
        fetchMailTemplates,
        "템플릿을 불러오지 못했어요",
    );
    const templates = data?.filter((item) => item.type === "CAMPAIGN") ?? [];
    const [name, setName] = useState("");
    const [code, setCode] = useState("");

    async function handleSubmit(event: React.FormEvent) {
        event.preventDefault();
        try {
            const created = await run(() =>
                createCampaign({ campaignName: name, templateCode: code }),
            );
            if (created) {
                router.replace(`${BACK.href}/${created.campaignId}`);
            }
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "만들지 못했어요"),
            });
        }
    }

    return (
        <MailDetailFrame title="캠페인 만들기" back={BACK}>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            <form
                onSubmit={handleSubmit}
                className="mx-auto flex w-full max-w-120 flex-col gap-4"
            >
                <TextField
                    label="캠페인 이름 (받는 사람에게 보이지 않아요)"
                    maxLength={100}
                    value={name}
                    onChange={(event) => setName(event.target.value)}
                />
                <TemplateSelect
                    templates={templates}
                    value={code}
                    onChange={setCode}
                />
                {data && templates.length === 0 && (
                    <p className="text-body-sm text-text-secondary">
                        캠페인용 템플릿이 없어요. 템플릿 탭에서 먼저 만들어
                        주세요.
                    </p>
                )}
                <Button
                    type="submit"
                    size="medium"
                    loading={pending}
                    disabled={!name.trim() || !code}
                >
                    작성 시작
                </Button>
            </form>
        </MailDetailFrame>
    );
}
