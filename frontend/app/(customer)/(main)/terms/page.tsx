import { OPERATOR, SERVICE_NAME } from "@/lib/constants/service";
import { LegalDocument, type LegalSection } from "../_components/LegalDocument";

const SECTIONS: LegalSection[] = [
    {
        title: "1. 서비스",
        items: [
            `${SERVICE_NAME}는 손님이 가게의 음식을 주문하고 결제할 수 있게 해 주는 서비스예요.`,
            "지금은 실제 결제와 배달은 이루어지지 않아요.",
        ],
    },
    {
        title: "2. 가입과 로그인",
        items: [
            "카카오, 네이버, 구글 계정으로 처음 로그인하면 회원으로 가입돼요.",
            "만 14세 이상만 쓸 수 있어요.",
            "다른 사람의 계정이나 정보를 쓰면 안 돼요.",
        ],
    },
    {
        title: "3. 주문과 결제",
        items: [
            "결제가 끝나면 가게에 주문이 전달돼요.",
            "결제는 토스페이먼츠를 통해 이루어져요.",
            "메뉴와 가격은 가게가 정해요. 주문한 뒤 가격이 바뀌어도 이미 결제한 금액은 그대로예요.",
        ],
    },
    {
        title: "4. 취소와 환불",
        items: [
            "가게가 주문을 수락하기 전에는 직접 취소할 수 있고, 결제한 금액을 모두 돌려드려요.",
            "가게가 주문을 거절하면 자동으로 전액 환불돼요.",
            "가게가 조리를 시작한 뒤에는 앱에서 취소할 수 없어요. 음식에 문제가 있으면 아래 문의처로 알려 주세요.",
            "카드사나 은행에 따라 환불이 며칠 늦게 보일 수 있어요.",
        ],
    },
    {
        title: "5. 리뷰",
        items: [
            "조리가 끝난 주문만 7일 안에 리뷰를 쓸 수 있어요.",
            "욕설, 광고, 거짓 내용, 다른 사람의 개인정보는 쓰면 안 돼요.",
        ],
    },
    {
        title: "6. 이용 제한",
        items: [
            "서비스를 방해하거나 다른 사람에게 피해를 주면 이용을 막을 수 있어요.",
        ],
    },
    {
        title: "7. 회원 탈퇴",
        items: [
            "내 정보에서 언제든 탈퇴할 수 있어요. 진행 중인 주문이나 환불이 있으면 끝난 뒤에 탈퇴할 수 있어요.",
        ],
    },
    {
        title: "8. 책임",
        items: [
            "음식은 가게가 만들고 책임져요. 주문과 결제 기능에 문제가 있어 생긴 손해는 관련 법에 따라 저희가 책임져요.",
        ],
    },
    {
        title: "9. 약관 변경",
        items: [
            "약관을 바꾸면 시행 7일 전부터 이 페이지에 알려 드려요. 회원에게 불리한 내용이면 30일 전부터 알려 드려요.",
        ],
    },
    {
        title: "10. 문의",
        id: "contact",
        items: [`운영자 ${OPERATOR.name} · ${OPERATOR.email}`],
    },
];

/** 이용약관. "/terms" 경로. */
export default function TermsPage() {
    return <LegalDocument href="/terms" sections={SECTIONS} />;
}
