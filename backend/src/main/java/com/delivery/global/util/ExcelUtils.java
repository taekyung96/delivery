package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** 엑셀(xlsx) 만들기. */
public final class ExcelUtils {

    /** 한 파일에 담는 최대 건수. */
    public static final int MAX_ROWS = 10_000;

    private ExcelUtils() {
    }

    /** 한 파일에 담을 수 없는 건수면 INVALID_INPUT. */
    public static void requireWithinLimit(long count) {
        if (count > MAX_ROWS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "한 번에 %,d건까지 받을 수 있어요. 기간을 줄여 주세요".formatted(MAX_ROWS));
        }
    }

    /**
     * 첫 줄에 열 이름을 둔 시트 하나짜리 파일. 숫자는 숫자 칸, 나머지는 글자 칸으로 써서 수식이 실행되지 않게 한다.
     *
     * @param rows 칸 값이 null이면 빈칸
     */
    public static byte[] write(String sheetName, List<String> headers, List<? extends List<?>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle text = style(workbook, "@");
            CellStyle number = style(workbook, "#,##0");
            for (int column = 0; column < headers.size(); column++) {
                sheet.setDefaultColumnStyle(column, text);
                sheet.setColumnWidth(column, 24 * 256);
            }
            writeRow(sheet.createRow(0), headers, text, number);
            for (int i = 0; i < rows.size(); i++) {
                writeRow(sheet.createRow(i + 1), rows.get(i), text, number);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static CellStyle style(Workbook workbook, String format) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(format));
        return style;
    }

    private static void writeRow(Row row, List<?> values, CellStyle text, CellStyle number) {
        for (int column = 0; column < values.size(); column++) {
            Cell cell = row.createCell(column);
            Object value = values.get(column);
            if (value instanceof Number amount) {
                cell.setCellValue(amount.doubleValue());
                cell.setCellStyle(number);
            } else {
                if (value != null) {
                    cell.setCellValue(value.toString());
                }
                cell.setCellStyle(text);
            }
        }
    }
}
