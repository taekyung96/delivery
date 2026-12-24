/** 카카오 우편번호 서비스(키 없음). https://postcode.map.kakao.com/guide */
const SCRIPT_URL =
    "https://t1.kakaocdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js";

/** 고른 주소 중 쓰는 값. 지번과 도로명이 1:N이면 roadAddress가 비어 있다. */
interface PostcodeResult {
    address: string;
    roadAddress: string;
}

type PostcodeConstructor = new (options: {
    oncomplete: (result: PostcodeResult) => void;
    width: string;
    height: string;
}) => { embed: (element: HTMLElement) => void };

declare global {
    interface Window {
        kakao?: { Postcode?: PostcodeConstructor };
    }
}

let loading: Promise<PostcodeConstructor> | null = null;

function loadPostcode(): Promise<PostcodeConstructor> {
    loading ??= new Promise<PostcodeConstructor>((resolve, reject) => {
        const script = document.createElement("script");
        const fail = () => {
            // 다시 시도할 수 있게 실패한 요청은 남기지 않는다
            loading = null;
            script.remove();
            reject(new Error("postcode"));
        };
        script.src = SCRIPT_URL;
        script.onload = () =>
            window.kakao?.Postcode ? resolve(window.kakao.Postcode) : fail();
        script.onerror = fail;
        document.head.append(script);
    });
    return loading;
}

/**
 * 주소 검색 화면을 element 안에 그린다.
 * @param isActive 스크립트를 받는 사이 화면이 닫혔는지 확인한다
 */
export async function embedPostcode(
    element: HTMLElement,
    onSelect: (address: string) => void,
    isActive: () => boolean,
): Promise<void> {
    const Postcode = await loadPostcode();
    if (!isActive()) {
        return;
    }
    element.replaceChildren();
    new Postcode({
        oncomplete: (result) => onSelect(result.roadAddress || result.address),
        width: "100%",
        height: "100%",
    }).embed(element);
}
