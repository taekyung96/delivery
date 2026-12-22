package com.delivery.code.service;

import com.delivery.code.vo.CodeCreateRequestVo;
import com.delivery.code.vo.CodeGroupResponseVo;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.code.vo.CodeUpdateRequestVo;

import java.util.List;

/**
 * 운영자의 공통 코드 관리. 관리 대상이 아닌 묶음은 NOT_FOUND. 삭제는 없다.
 */
public interface CodeAdminService {

    List<CodeGroupResponseVo> findGroups();

    CodeResponseVo createCode(String groupCode, CodeCreateRequestVo request);

    /** 이름·사용 여부를 바꾼다. 사용 중인 마지막 항목은 끌 수 없다. */
    CodeResponseVo updateCode(String groupCode, String code, CodeUpdateRequestVo request);

    /** 전체 순서를 저장한다. 지금 항목과 목록이 다르면 거절한다. */
    List<CodeResponseVo> reorderCodes(String groupCode, List<String> codes);
}
