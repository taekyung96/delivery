/**
 * 공용 코드값 1건. backend CodeResponseVo와 짝을 이룬다 (ADR 0005).
 */
export interface CodeItem {
    code: string;
    codeName: string;
    /** false면 새로 고를 수 없다. 이미 고른 값의 이름은 그대로 보여 준다. */
    use: boolean;
}

/** 운영자 화면의 코드 묶음. count는 사용 안 함을 포함한 항목 수. */
export interface CodeGroup {
    groupCode: string;
    groupName: string;
    count: number;
}
