package com.delivery.file.attachment;

import com.delivery.file.vo.CheckedFileVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * 첨부파일의 크기·확장자·내용을 확인하고 원본 이름을 정리한다 (ADR 0034).
 */
@Component
public class AttachmentInspector {

    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final int NAME_MAX_LENGTH = 100;

    /** 받는 확장자와 내려 줄 때의 content type. 브라우저가 보낸 content type은 쓰지 않는다. */
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "pdf", "application/pdf",
            "hwp", "application/x-hwp",
            "hwpx", "application/hwp+zip",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png");

    public CheckedFileVo inspect(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "빈 파일은 올릴 수 없어요");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, "파일 하나는 10MB까지예요");
        }
        String name = cleanName(file.getOriginalFilename());
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String contentType = name.lastIndexOf('.') < 0 ? null : CONTENT_TYPES.get(extension);
        if (contentType == null) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, "올릴 수 없는 형식이에요");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        boolean matches = switch (extension) {
            case "pdf" -> startsWith(content, "%PDF-");
            case "jpg", "jpeg" -> isImage(content, "JPEG");
            case "png" -> isImage(content, "png");
            case "hwp" -> isHwp(content);
            case "hwpx" -> isZipDocument(content, "mimetype");
            case "xlsx" -> isZipDocument(content, "xl/workbook.xml");
            case "docx" -> isZipDocument(content, "word/document.xml");
            default -> isZipDocument(content, "ppt/presentation.xml");
        };
        if (!matches) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, "파일 내용이 확장자와 달라요");
        }
        return new CheckedFileVo(name, extension, contentType, content);
    }

    /** 경로, 제어 문자, 방향 바꿈 같은 보이지 않는 문자를 빼고 확장자를 살려 100자 안으로 줄인다. */
    static String cleanName(String original) {
        String name = original == null ? "" : original;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1)
                .replaceAll("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]", "")
                .strip();
        int length = name.codePointCount(0, name.length());
        if (length <= NAME_MAX_LENGTH) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        String suffix = dot < 0 || name.length() - dot > 10 ? "" : name.substring(dot);
        int keep = NAME_MAX_LENGTH - suffix.length();
        return name.substring(0, name.offsetByCodePoints(0, keep)) + suffix;
    }

    private static boolean startsWith(byte[] content, String prefix) {
        byte[] expected = prefix.getBytes(StandardCharsets.US_ASCII);
        return content.length >= expected.length && Arrays.equals(content, 0, expected.length,
                expected, 0, expected.length);
    }

    /** 헤더만 읽어 형식을 판별한다(디코딩하지 않는다). */
    private static boolean isImage(byte[] content, String format) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            return readers.hasNext() && readers.next().getFormatName().equalsIgnoreCase(format);
        } catch (IOException e) {
            return false;
        }
    }

    /** 한글 5.0 문서 — OLE2 안의 FileHeader 스트림으로 doc·xls와 구분한다. */
    private static boolean isHwp(byte[] content) {
        try (POIFSFileSystem fileSystem = new POIFSFileSystem(new ByteArrayInputStream(content));
                InputStream header = fileSystem.createDocumentInputStream("FileHeader")) {
            return startsWith(header.readNBytes(17), "HWP Document File");
        } catch (IOException | RuntimeException e) {
            // 깨진 파일은 POI가 여러 종류의 예외를 던진다
            return false;
        }
    }

    /**
     * 압축을 풀지 않고 항목 이름만 본다(압축 폭탄 방지). hwpx만 mimetype 항목의 앞부분을 읽는다.
     * 매크로(vbaProject.bin)가 든 문서는 거절한다.
     */
    private static boolean isZipDocument(byte[] content, String requiredEntry) {
        Path temp = null;
        try {
            // ZipFile은 파일 끝의 목록만 읽지만 파일 경로가 필요하다
            temp = Files.createTempFile("attachment-", ".zip");
            Files.write(temp, content);
            try (ZipFile zip = new ZipFile(temp.toFile())) {
                if (zip.stream().anyMatch(e -> e.getName().toLowerCase(Locale.ROOT).endsWith("vbaproject.bin"))) {
                    throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, "매크로가 든 문서는 올릴 수 없어요");
                }
                ZipEntry entry = zip.getEntry(requiredEntry);
                if (entry == null) {
                    return false;
                }
                if (!requiredEntry.equals("mimetype")) {
                    return true;
                }
                try (InputStream input = zip.getInputStream(entry)) {
                    return new String(input.readNBytes(64), StandardCharsets.US_ASCII).strip()
                            .equals("application/hwp+zip");
                }
            }
        } catch (ZipException | IllegalArgumentException e) {
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException e) {
                    temp.toFile().deleteOnExit();
                }
            }
        }
    }
}
