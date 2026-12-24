"use client";

import { useState } from "react";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { Dialog } from "@/components/common/Dialog";
import { OtpRecoveryCodes } from "@/components/common/OtpRecoveryCodes";
import { OtpSetupForm } from "@/components/common/OtpSetupForm";
import { useToast } from "@/components/common/Toast";
import { confirmMyOtp, setupMyOtp } from "@/lib/api/auth";
import { changeSystemSetting } from "@/lib/api/adminQuery";
import { messageOf } from "@/lib/api/client";
import type { OtpSetup } from "@/types/auth";

/** 스위치를 눌렀을 때 여는 창. connect는 내 인증 앱이 아직 연결되지 않은 경우다. */
export type AdminOtpDialog = "connect" | "turnOn" | "turnOff";

interface AdminOtpDialogsProps {
    dialog: AdminOtpDialog;
    onClose: () => void;
    onChanged: () => void;
}

/** 2차 인증 켜기·끄기 확인과, 켜기 전 내 인증 앱 연결(연결 → 복구 코드 → 설정 켜짐). */
export function AdminOtpDialogs({
    dialog,
    onClose,
    onChanged,
}: AdminOtpDialogsProps) {
    const [setup, setSetup] = useState<OtpSetup | null>(null);
    const [codes, setCodes] = useState<string[] | null>(null);
    const { showToast } = useToast();

    async function change(value: "Y" | "N") {
        await changeSystemSetting("ADMIN_OTP_ENABLED", value);
        onChanged();
    }

    if (codes) {
        return (
            // 복구 코드는 지금만 볼 수 있어 배경·Esc로 닫히지 않는다
            <Dialog
                open
                onClose={onClose}
                closeDisabled
                title="복구 코드를 저장해 주세요"
            >
                <p className="text-body-sm text-text-secondary">
                    휴대폰을 잃어버렸을 때 이 코드로 로그인해요. 코드마다 한
                    번만 쓸 수 있고, 지금만 볼 수 있어요.
                </p>
                <OtpRecoveryCodes
                    codes={codes}
                    onDone={async () => {
                        try {
                            await change("Y");
                        } catch (e) {
                            showToast({
                                variant: "error",
                                message: messageOf(e, "설정을 바꾸지 못했어요"),
                            });
                        }
                    }}
                />
            </Dialog>
        );
    }
    if (setup) {
        return (
            <Dialog open onClose={onClose} title="인증 앱을 연결해 주세요">
                <p className="text-body-sm text-text-secondary">
                    휴대폰의 인증 앱(Google Authenticator 등)에 연결해 주세요.
                </p>
                <OtpSetupForm
                    setup={setup}
                    onConfirm={async (code) =>
                        setCodes((await confirmMyOtp(code)).recoveryCodes)
                    }
                />
            </Dialog>
        );
    }
    if (dialog === "turnOff") {
        return (
            <ConfirmDialog
                open
                onClose={onClose}
                title="2차 인증을 끌까요?"
                confirmLabel="끄기"
                variant="primary"
                onConfirm={() => change("N")}
                errorMessage="설정을 바꾸지 못했어요"
            >
                <p className="text-body-sm text-text-secondary">
                    끄면 모든 운영자가 비밀번호만으로 로그인해요.
                </p>
            </ConfirmDialog>
        );
    }
    return (
        <ConfirmDialog
            open
            onClose={onClose}
            title="2차 인증을 켤까요?"
            confirmLabel={dialog === "connect" ? "인증 앱 연결하기" : "켜기"}
            variant="primary"
            onConfirm={async () => {
                if (dialog === "connect") {
                    setSetup(await setupMyOtp());
                } else {
                    await change("Y");
                }
            }}
            errorMessage="설정을 바꾸지 못했어요"
        >
            <p className="text-body-sm text-text-secondary">
                켜면 모든 운영자가 다음 로그인부터 인증 앱의 6자리 코드를
                입력해요.
                {dialog === "connect" && (
                    <>
                        {" "}
                        켠 뒤에 로그인하지 못하는 일이 없도록{" "}
                        <strong>내 인증 앱부터 연결해 주세요.</strong>
                    </>
                )}
            </p>
        </ConfirmDialog>
    );
}
