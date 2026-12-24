package com.delivery.mail.service.impl;

import com.delivery.global.util.ExcelUtils;
import com.delivery.mail.vo.MailVariableResponseVo;

import java.util.ArrayList;
import java.util.List;

/** 명단 엑셀 만들기. 값은 항상 문자열 칸으로 써서 수식이 실행되지 않게 한다. */
final class MailRecipientWorkbook {

    static final String EMAIL_HEADER = "이메일";
    static final String REASON_HEADER = "이유";

    private MailRecipientWorkbook() {
    }

    static List<String> headers(List<MailVariableResponseVo> variables) {
        List<String> headers = new ArrayList<>(List.of(EMAIL_HEADER));
        variables.forEach(variable -> headers.add(variable.label()));
        return headers;
    }

    /** 첫 줄에 열 이름만 있는 빈 양식. */
    static byte[] form(List<MailVariableResponseVo> variables) {
        return write(headers(variables), List.of());
    }

    static byte[] write(List<String> headers, List<List<String>> rows) {
        return ExcelUtils.write("명단", headers, rows);
    }
}
