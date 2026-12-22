package com.delivery.mail.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.util.EmailUtils;
import com.delivery.mail.entity.ExcludeReason;
import com.delivery.mail.vo.MailVariableResponseVo;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 명단 파일(xlsx·CSV)을 내용으로 구분해 읽고 줄마다 보낼 수 있는지 검사한다. 파일은 저장하지 않는다.
 */
final class MailRecipientFileReader {

    static final int MAX_BYTES = 2 * 1024 * 1024;
    static final int MAX_ROWS = 1000;
    private static final long MAX_ZIP_ENTRY_BYTES = 20L * 1024 * 1024;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MAX_NAME_LENGTH = 50;
    private static final Pattern EMAIL = Pattern.compile("[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>]+");

    static {
        // 압축을 풀면 아주 커지는 파일(압축 폭탄)을 막는다
        ZipSecureFile.setMaxEntrySize(MAX_ZIP_ENTRY_BYTES);
    }

    /**
     * 명단 한 줄.
     *
     * @param values      치환 값. 비어 있는 선택 값은 기본값으로 채운다
     * @param reason      보낼 수 있으면 null
     * @param variableKey 값이 없거나 잘못된 치환문자
     */
    record Line(int rowNo, String email, Map<String, String> values, ExcludeReason reason, String variableKey) {
    }

    private record Raw(int rowNo, List<String> cells) {
    }

    private MailRecipientFileReader() {
    }

    static List<Line> read(byte[] content, List<MailVariableResponseVo> variables) {
        if (content.length == 0 || content.length > MAX_BYTES) {
            throw invalid("2MB 이하 파일을 올려 주세요");
        }
        List<Raw> rows = isZip(content) ? readExcel(content) : readCsv(content);
        if (rows.isEmpty()) {
            throw invalid("파일에 내용이 없어요");
        }
        List<Integer> columns = columns(rows.getFirst().cells(), MailRecipientWorkbook.headers(variables));
        List<Raw> data = rows.subList(1, rows.size());
        if (data.isEmpty()) {
            throw invalid("받는 사람이 없어요");
        }
        if (data.size() > MAX_ROWS) {
            throw invalid("한 번에 1,000명까지 올릴 수 있어요");
        }
        Set<String> emails = new HashSet<>();
        return data.stream().map(row -> check(row, columns, variables, emails)).toList();
    }

    private static Line check(Raw row, List<Integer> columns, List<MailVariableResponseVo> variables,
                              Set<String> emails) {
        String email = cell(row, columns.getFirst());
        Map<String, String> values = new LinkedHashMap<>();
        ExcludeReason reason = null;
        String variableKey = null;
        if (email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches()) {
            reason = ExcludeReason.INVALID_EMAIL;
        }
        for (int i = 0; i < variables.size(); i++) {
            MailVariableResponseVo variable = variables.get(i);
            String value = cell(row, columns.get(i + 1));
            if (value.isEmpty() && !variable.required()) {
                value = variable.defaultValue();
            }
            values.put(variable.key(), value);
            ExcludeReason problem = valueProblem(variable, value);
            if (reason == null && problem != null) {
                reason = problem;
                variableKey = variable.key();
            }
        }
        if (reason == null && !emails.add(EmailUtils.normalize(email))) {
            reason = ExcludeReason.DUPLICATE_EMAIL;
        }
        return new Line(row.rowNo(), email, values, reason, variableKey);
    }

    /** 회원 발송과 함께 쓰는 값 검사. */
    static ExcludeReason valueProblem(MailVariableResponseVo variable, String value) {
        if (value == null || value.isEmpty()) {
            return variable.required() ? ExcludeReason.MISSING_VALUE : null;
        }
        boolean tooLongName = variable.key().equals("userName") && value.length() > MAX_NAME_LENGTH;
        return tooLongName || !MailTemplateRules.isValidValue(value) ? ExcludeReason.INVALID_VALUE : null;
    }

    private static String cell(Raw row, int column) {
        return column < row.cells().size() ? row.cells().get(column).strip() : "";
    }

    /** 열 이름으로 위치를 찾는다. 모자라거나 겹치면 거부하고 모르는 열은 무시한다. */
    private static List<Integer> columns(List<String> header, List<String> required) {
        List<String> names = header.stream().map(String::strip).toList();
        List<Integer> result = new ArrayList<>();
        for (String name : required) {
            int index = names.indexOf(name);
            if (index < 0) {
                throw invalid("\"" + name + "\" 열이 없어요");
            }
            if (index != names.lastIndexOf(name)) {
                throw invalid("\"" + name + "\" 열이 두 개예요");
            }
            result.add(index);
        }
        return result;
    }

    private static boolean isZip(byte[] content) {
        return content.length > 3 && content[0] == 'P' && content[1] == 'K' && content[2] == 3 && content[3] == 4;
    }

    private static List<Raw> readExcel(byte[] content) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.KOREA);
            // 수식 칸은 엑셀이 저장해 둔 계산 결과를 읽는다
            formatter.setUseCachedValuesForFormulaCells(true);
            List<Raw> rows = new ArrayList<>();
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                for (int column = 0; column < row.getLastCellNum(); column++) {
                    Cell cell = row.getCell(column);
                    cells.add(cell == null ? "" : formatter.formatCellValue(cell));
                }
                add(rows, row.getRowNum() + 1, cells);
            }
            return rows;
        } catch (BusinessException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw invalid("엑셀 파일을 열 수 없어요. 다시 저장해서 올려 주세요");
        }
    }

    private static List<Raw> readCsv(byte[] content) {
        // 암호가 걸린 xlsx·xls(OLE2 서명)와 그림 같은 이진 파일은 CSV로 읽지 않는다
        if ((content[0] & 0xFF) == 0xD0 || hasZeroByte(content)) {
            throw invalid("암호 없는 .xlsx 또는 CSV 파일만 올릴 수 있어요");
        }
        String text = decode(content, StandardCharsets.UTF_8);
        if (text == null) {
            text = decode(content, Charset.forName("MS949"));
        }
        if (text == null) {
            throw invalid("파일의 글자를 읽을 수 없어요. UTF-8 CSV로 저장해 주세요");
        }
        try {
            List<Raw> rows = new ArrayList<>();
            for (CSVRecord record : CSVFormat.DEFAULT.parse(new StringReader(text.replaceFirst("^\uFEFF", "")))) {
                add(rows, (int) record.getRecordNumber(), record.stream().toList());
            }
            return rows;
        } catch (BusinessException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw invalid("CSV 형식이 올바르지 않아요");
        }
    }

    /** 완전히 빈 줄은 건너뛰고, 너무 많으면 더 읽지 않는다. */
    private static void add(List<Raw> rows, int rowNo, List<String> cells) {
        if (cells.stream().allMatch(String::isBlank)) {
            return;
        }
        if (rows.size() > MAX_ROWS) {
            throw invalid("한 번에 1,000명까지 올릴 수 있어요");
        }
        rows.add(new Raw(rowNo, cells));
    }

    private static boolean hasZeroByte(byte[] content) {
        for (byte b : content) {
            if (b == 0) {
                return true;
            }
        }
        return false;
    }

    private static String decode(byte[] content, Charset charset) {
        try {
            return charset.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    private static RuntimeException invalid(String message) {
        return MailTemplateRules.invalid(message);
    }
}
