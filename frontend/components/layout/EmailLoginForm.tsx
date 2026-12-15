"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { Button } from "@/components/common/Button";
import { TextField } from "@/components/common/TextField";
import { login, logout } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import type { MemberRole } from "@/types/auth";

interface EmailLoginFormProps {
    title: string;
    expectedRole: MemberRole;
    /** 로그인 성공 후 이동할 화면 */
    successPath: string;
    /** 다른 역할 계정으로 로그인했을 때 보여 줄 문구 */
    wrongRoleMessage: string;
}

/**
 * 사장님·운영자 이메일 로그인 폼. 다른 역할 계정으로 로그인하면 바로 로그아웃하고 안내한다.
 */
export function EmailLoginForm({
    title,
    expectedRole,
    successPath,
    wrongRoleMessage,
}: EmailLoginFormProps) {
    const router = useRouter();
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            const member = await login({ email, password });
            if (member.role !== expectedRole) {
                await logout();
                setError(wrongRoleMessage);
                return;
            }
            router.replace(successPath);
        } catch (e) {
            setError(
                e instanceof ApiError
                    ? e.message
                    : "로그인하지 못했어요. 잠시 후 다시 시도해 주세요",
            );
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <main className="flex flex-1 items-center justify-center px-4 py-10">
            <form
                onSubmit={handleSubmit}
                noValidate
                className="flex w-full max-w-sm flex-col gap-6"
            >
                <h1 className="text-title-2 text-text-primary">{title}</h1>
                <div className="flex flex-col gap-4">
                    <TextField
                        label="이메일"
                        type="email"
                        autoComplete="username"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        required
                    />
                    <TextField
                        label="비밀번호"
                        type="password"
                        autoComplete="current-password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        required
                    />
                </div>
                {error && (
                    <p role="alert" className="text-label text-danger-text">
                        {error}
                    </p>
                )}
                <Button
                    type="submit"
                    disabled={submitting || !email || !password}
                >
                    {submitting ? "로그인 중" : "로그인"}
                </Button>
            </form>
        </main>
    );
}
