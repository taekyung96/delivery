package com.delivery.file.attachment;

import com.delivery.file.vo.CheckedFileVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;

import static com.delivery.file.attachment.AttachmentFixtures.image;
import static com.delivery.file.attachment.AttachmentFixtures.ole;
import static com.delivery.file.attachment.AttachmentFixtures.pdf;
import static com.delivery.file.attachment.AttachmentFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 첨부파일 형식·크기 검사와 이름 정리. */
class AttachmentInspectorTest {

    private final AttachmentInspector inspector = new AttachmentInspector();

    @Test
    void allowedFormats_passWithFixedContentType() throws IOException {
        assertThat(inspect("a.pdf", pdf()).contentType()).isEqualTo("application/pdf");
        assertThat(inspect("a.PNG", image("png")).contentType()).isEqualTo("image/png");
        assertThat(inspect("a.jpg", image("jpg")).contentType()).isEqualTo("image/jpeg");
        assertThat(inspect("a.jpeg", image("jpg")).contentType()).isEqualTo("image/jpeg");
        assertThat(inspect("a.hwp", ole("FileHeader", "HWP Document File V5")).extension()).isEqualTo("hwp");
        assertThat(inspect("a.hwpx", zip("mimetype", "application/hwp+zip")).extension()).isEqualTo("hwpx");
        assertThat(inspect("a.xlsx", zip("xl/workbook.xml", "<x/>")).extension()).isEqualTo("xlsx");
        assertThat(inspect("a.docx", zip("word/document.xml", "<x/>")).extension()).isEqualTo("docx");
        assertThat(inspect("a.pptx", zip("ppt/presentation.xml", "<x/>")).extension()).isEqualTo("pptx");
    }

    @Test
    void renamedOrMacroFiles_areRejected() throws IOException {
        byte[] exe = "MZ\u0090\u0000program".getBytes();
        for (String name : new String[] {"a.pdf", "a.jpg", "a.png", "a.hwp", "a.hwpx", "a.xlsx", "a.docx",
                "a.pptx"}) {
            assertRejected(name, exe);
        }
        byte[] plainZip = zip("readme.txt", "hi");
        assertRejected("a.xlsx", plainZip);
        assertRejected("a.docx", plainZip);
        assertRejected("a.hwpx", plainZip);
        assertRejected("a.hwpx", zip("mimetype", "application/zip"));
        assertRejected("a.hwp", ole("Workbook", "xls"));
        assertRejected("a.hwp", ole("FileHeader", "something else"));
        assertRejected("a.jpg", image("png"));
        assertRejected("a.xlsx", zip("xl/workbook.xml", "<x/>", "xl/vbaProject.bin", "macro"));
        assertRejected("a.docx", zip("word/document.xml", "<x/>", "word/VBAPROJECT.BIN", "macro"));
        assertRejected("a.zip", plainZip);
        assertRejected("a.xlsm", zip("xl/workbook.xml", "<x/>"));
        assertRejected("pdf", pdf());
    }

    @Test
    void sizeLimit_isTenMegabytes() {
        byte[] max = new byte[10 * 1024 * 1024];
        System.arraycopy(pdf(), 0, max, 0, 5);
        assertThat(inspect("a.pdf", max).content()).hasSize(max.length);
        assertThatThrownBy(() -> inspect("a.pdf", new byte[max.length + 1]))
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_TOO_LARGE);
        assertThatThrownBy(() -> inspect("a.pdf", new byte[0])).isInstanceOf(BusinessException.class);
    }

    @Test
    void fileName_losesPathAndHiddenCharacters_andKeepsExtension() {
        assertThat(AttachmentInspector.cleanName("C:\\a\\..\\b/안내\u202Efdp\u0000.pdf")).isEqualTo("안내fdp.pdf");
        String longName = AttachmentInspector.cleanName("가".repeat(200) + ".pdf");
        assertThat(longName).hasSize(100).endsWith("가.pdf");
    }

    private CheckedFileVo inspect(String name, byte[] content) {
        return inspector.inspect(new MockMultipartFile("file", name, "text/html", content));
    }

    private void assertRejected(String name, byte[] content) {
        assertThatThrownBy(() -> inspect(name, content)).as(name)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_FILE_TYPE);
    }
}
