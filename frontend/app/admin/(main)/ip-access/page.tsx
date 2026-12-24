import { IpAccessPage } from "./_components/IpAccessPage";

// 로그인 확인 전에는 레이아웃이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 접속 IP 관리. "/admin/ip-access" 경로. */
export default function Page() {
    return <IpAccessPage />;
}
