import { SettingsPage } from "./_components/SettingsPage";

// 로그인 확인 전에는 레이아웃이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 시스템 설정. "/admin/settings" 경로. */
export default function Page() {
    return <SettingsPage />;
}
