/**
 * 받침 유무에 따라 "을"·"를" 중 알맞은 조사를 돌려준다. 메뉴·가게 이름처럼 바뀌는 명사
 * 뒤에 붙일 때 쓴다(예: 삭제 확인 문구).
 */
export function objectParticle(word: string): "을" | "를" {
    return hasFinalConsonant(word) ? "을" : "를";
}

/** 받침 유무에 따른 "이"·"가". 예: 김운영이, 이수가. */
export function subjectParticle(word: string): "이" | "가" {
    return hasFinalConsonant(word) ? "이" : "가";
}

function hasFinalConsonant(word: string): boolean {
    const last = word.trim().slice(-1);
    const code = last.charCodeAt(0);
    // 숫자는 읽는 소리를 따른다 — 이·사·오·구만 받침이 없다
    if (/\d/.test(last)) {
        return !"2459".includes(last);
    }
    // 한글 음절(가~힣) 범위 밖이면(영문 등) 받침이 있다고 본다
    if (code < 0xac00 || code > 0xd7a3) {
        return true;
    }
    return (code - 0xac00) % 28 !== 0;
}
