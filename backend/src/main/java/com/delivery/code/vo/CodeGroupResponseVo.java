package com.delivery.code.vo;

/** 운영자 화면의 코드 묶음 1건. count는 사용 안 함을 포함한 항목 수. */
public record CodeGroupResponseVo(String groupCode, String groupName, long count) {
}
