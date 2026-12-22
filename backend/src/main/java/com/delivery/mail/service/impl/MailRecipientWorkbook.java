package com.delivery.mail.service.impl;

import com.delivery.mail.vo.MailVariableResponseVo;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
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
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("명단");
            CellStyle text = workbook.createCellStyle();
            text.setDataFormat(workbook.createDataFormat().getFormat("@"));
            for (int column = 0; column < headers.size(); column++) {
                sheet.setDefaultColumnStyle(column, text);
                sheet.setColumnWidth(column, 24 * 256);
            }
            writeRow(sheet.createRow(0), headers, text);
            for (int i = 0; i < rows.size(); i++) {
                writeRow(sheet.createRow(i + 1), rows.get(i), text);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void writeRow(Row row, List<String> values, CellStyle style) {
        for (int column = 0; column < values.size(); column++) {
            var cell = row.createCell(column);
            cell.setCellValue(values.get(column));
            cell.setCellStyle(style);
        }
    }
}
