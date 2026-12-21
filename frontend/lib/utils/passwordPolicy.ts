/**
 * 비밀번호 조합·길이 규칙(S4, KISA 기준)을 화면에서도 실시간으로 검사한다.
 * backend `PasswordPolicy.countClasses`/`validate`와 같은 조건(영문 대·소문자, 숫자, 특수문자 중
 * 3종 이상이면 8자 이상, 2종 이상이면 10자 이상, 64자 이하)만 본다.
 * 흔한 비밀번호·이메일 아이디 포함 금지(A4)는 서버에서만 검사하고, 화면은 서버가 돌려준 오류 문구를 그대로 보여준다.
 */
const THREE_CLASSES = 3;
const TWO_CLASSES = 2;
const MIN_LENGTH_WITH_THREE_CLASSES = 8;
const MIN_LENGTH_WITH_TWO_CLASSES = 10;
const MAX_LENGTH = 64;

/** 영문 대문자·소문자·숫자·특수문자(그 외 출력 가능한 공백 아닌 ASCII) 중 몇 종을 포함하는지 센다. */
function countClasses(password: string): number {
    let upper = false;
    let lower = false;
    let digit = false;
    let special = false;
    for (let i = 0; i < password.length; i++) {
        const code = password.charCodeAt(i);
        if (code >= 65 && code <= 90) {
            upper = true;
        } else if (code >= 97 && code <= 122) {
            lower = true;
        } else if (code >= 48 && code <= 57) {
            digit = true;
        } else if (code >= 33 && code <= 126) {
            // 출력 가능한 ASCII(0x21~0x7E)에서 영문·숫자를 뺀 나머지 = 특수문자
            special = true;
        }
    }
    return (
        (upper ? 1 : 0) + (lower ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0)
    );
}

/**
 * 비밀번호가 조합·길이 규칙을 만족하는지. 흔한 비밀번호·이메일 포함 여부는 보지 않는다(서버 전용).
 */
export function satisfiesPasswordComplexity(password: string): boolean {
    if (password.length === 0 || password.length > MAX_LENGTH) {
        return false;
    }
    const classes = countClasses(password);
    return (
        (classes >= THREE_CLASSES &&
            password.length >= MIN_LENGTH_WITH_THREE_CLASSES) ||
        (classes >= TWO_CLASSES &&
            password.length >= MIN_LENGTH_WITH_TWO_CLASSES)
    );
}

if (process.env.NODE_ENV !== "production") {
    // 자체 점검: 백엔드 PasswordPolicy 예시와 같은 결과인지 모듈 로드 시 한 번 확인한다
    console.assert(
        satisfiesPasswordComplexity("Ab1!defg") === true,
        "3종 8자는 통과해야 함",
    );
    console.assert(
        satisfiesPasswordComplexity("abcdefghij") === false,
        "1종 10자는 실패해야 함",
    );
    console.assert(
        satisfiesPasswordComplexity("abcdefgh12") === true,
        "2종 10자는 통과해야 함",
    );
    console.assert(
        satisfiesPasswordComplexity("Ab1!defg".repeat(10)) === false,
        "64자 초과는 실패해야 함",
    );
}
