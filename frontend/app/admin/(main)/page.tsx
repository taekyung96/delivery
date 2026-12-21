import { redirect } from "next/navigation";

// 로그인 확인 전에는 RoleGuardLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 운영자 첫 화면. "/admin" → "/admin/owners"로 바로 보낸다(1차는 사장님 관리만).
 */
export default function AdminHomePage() {
    redirect("/admin/owners");
}
