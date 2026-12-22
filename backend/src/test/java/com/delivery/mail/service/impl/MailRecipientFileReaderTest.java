package com.delivery.mail.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.mail.entity.ExcludeReason;
import com.delivery.mail.vo.MailVariableResponseVo;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class MailRecipientFileReaderTest {

    private static final List<MailVariableResponseVo> VARIABLES = List.of(
            new MailVariableResponseVo("userName", "이름", "김민준", true, true, null),
            new MailVariableResponseVo("v1", "담당자", "박", true, false, "고객센터"));

    private static List<MailRecipientFileReader.Line> csv(String text) {
        return MailRecipientFileReader.read(text.getBytes(StandardCharsets.UTF_8), VARIABLES);
    }

    @Test
    void xlsx_readsByColumnName_andKeepsFormulaTextAsValue() {
        byte[] file = MailRecipientWorkbook.write(List.of("담당자", "모르는 열", "이름", "이메일"),
                List.of(List.of("=1+1", "x", "김민준", "a@example.com"), List.of("", "", "", "")));

        assertThat(MailRecipientFileReader.read(file, VARIABLES)).singleElement().satisfies(line -> {
            assertThat(line.rowNo()).isEqualTo(2);
            assertThat(line.email()).isEqualTo("a@example.com");
            assertThat(line.values()).containsEntry("userName", "김민준").containsEntry("v1", "=1+1");
            assertThat(line.reason()).isNull();
        });
    }

    @Test
    void csv_utf8BomAndMs949() {
        String text = "이메일,이름,담당자\r\na@example.com,김민준,\r\n";
        assertThat(csv("\uFEFF" + text).getFirst().values()).containsEntry("v1", "고객센터");
        assertThat(MailRecipientFileReader.read(text.getBytes(Charset.forName("MS949")), VARIABLES)
                .getFirst().values()).containsEntry("userName", "김민준");
    }

    @Test
    void rows_areMarkedWithReason() {
        assertThat(csv("이메일,이름,담당자\n"
                + "a@example.com,가,\n"
                + "\n"
                + "kim@naver,나,\n"
                + "b@example.com,,\n"
                + "c@example.com,\"두\n줄\",\n"
                + "A@Example.com,라,\n"))
                .extracting(MailRecipientFileReader.Line::reason, MailRecipientFileReader.Line::variableKey)
                .containsExactly(tuple(null, null), tuple(ExcludeReason.INVALID_EMAIL, null),
                        tuple(ExcludeReason.MISSING_VALUE, "userName"),
                        tuple(ExcludeReason.INVALID_VALUE, "userName"),
                        tuple(ExcludeReason.DUPLICATE_EMAIL, null));
    }

    @Test
    void rejectsBadFiles() {
        assertThatThrownBy(() -> csv("이메일,이름\na@example.com,가\n")).hasMessageContaining("\"담당자\" 열이 없어요");
        assertThatThrownBy(() -> csv("이메일,이름,이름,담당자\n")).hasMessageContaining("두 개");
        assertThatThrownBy(() -> csv("이메일,이름,담당자\n")).hasMessageContaining("받는 사람이 없어요");
        assertThatThrownBy(() -> csv("이메일,이름,담당자\n" + "a@example.com,가,\n".repeat(1001)))
                .hasMessageContaining("1,000명");
        assertThat(csv("이메일,이름,담당자\n" + "a@example.com,가,\n".repeat(1000))).hasSize(1000);
        byte[] image = {(byte) 0x89, 'P', 'N', 'G', 0, 0, 1};
        byte[] oldExcel = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 1};
        byte[] brokenZip = {'P', 'K', 3, 4, 1, 2, 3};
        for (byte[] file : List.of(image, oldExcel, brokenZip, new byte[0],
                new byte[MailRecipientFileReader.MAX_BYTES + 1])) {
            assertThatThrownBy(() -> MailRecipientFileReader.read(file, VARIABLES))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
