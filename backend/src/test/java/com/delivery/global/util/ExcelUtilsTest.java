package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExcelUtilsTest {

    @Test
    void write_keepsNumbersAsNumbers_andNeverWritesFormula() throws Exception {
        byte[] content = ExcelUtils.write("매출", List.of("이름", "금액", "평균"),
                List.of(Arrays.asList("=1+1", 18000L, null)));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            var sheet = workbook.getSheet("매출");
            assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("금액");
            assertThat(sheet.getRow(1).getCell(0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(sheet.getRow(1).getCell(1).getNumericCellValue()).isEqualTo(18000);
            assertThat(sheet.getRow(1).getCell(1).getCellStyle().getDataFormatString()).isEqualTo("#,##0");
            assertThat(sheet.getRow(1).getCell(2).getCellType()).isEqualTo(CellType.BLANK);
        }
    }

    @Test
    void requireWithinLimit_rejectsMoreThanTenThousandRows() {
        assertThatCode(() -> ExcelUtils.requireWithinLimit(10_000)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ExcelUtils.requireWithinLimit(10_001)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("10,000건");
    }
}
