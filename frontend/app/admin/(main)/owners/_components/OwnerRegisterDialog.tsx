"use client";

import { InviteDialog } from "@/components/common/InviteDialog";
import { registerOwner, reissuePasswordSetupLink } from "@/lib/api/adminOwner";

/** 사장님 등록 대화상자 (D4·D9). 열 때마다 새로 마운트한다. */
export function OwnerRegisterDialog({
    onClose,
    onRegistered,
}: {
    onClose: () => void;
    onRegistered: () => void;
}) {
    return (
        <InviteDialog
            open
            onClose={onClose}
            onRegistered={onRegistered}
            title="사장님 등록"
            doneTitle="사장님을 등록했어요"
            notice="등록하면 이 이메일로 비밀번호 설정 링크를 보내요. 링크는 1시간 동안 한 번만 쓸 수 있어요."
            sentText="비밀번호 설정 메일을 보냈어요. 사장님이 1시간 안에 링크로 비밀번호를 정하면 로그인할 수 있어요."
            validate={(userName, email) =>
                userName && email ? null : "이메일과 이름을 모두 입력해 주세요"
            }
            register={(userName, email) => registerOwner({ userName, email })}
            resend={reissuePasswordSetupLink}
        />
    );
}
