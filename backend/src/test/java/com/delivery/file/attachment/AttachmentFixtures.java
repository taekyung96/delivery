package com.delivery.file.attachment;

import org.apache.poi.poifs.filesystem.POIFSFileSystem;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 첨부파일 테스트용 최소 파일. */
public final class AttachmentFixtures {

    private AttachmentFixtures() {
    }

    public static byte[] pdf() {
        return "%PDF-1.7\n%test".getBytes(StandardCharsets.US_ASCII);
    }

    public static byte[] image(String format) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), format, out);
        return out.toByteArray();
    }

    /** 이름과 내용이 번갈아 오는 zip. */
    public static byte[] zip(String... namesAndContents) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                zip.putNextEntry(new ZipEntry(namesAndContents[i]));
                zip.write(namesAndContents[i + 1].getBytes(StandardCharsets.US_ASCII));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    /** 스트림 하나가 든 OLE2 파일. */
    public static byte[] ole(String streamName, String content) throws IOException {
        try (POIFSFileSystem fileSystem = new POIFSFileSystem();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            fileSystem.createDocument(new ByteArrayInputStream(content.getBytes(StandardCharsets.US_ASCII)),
                    streamName);
            fileSystem.writeFilesystem(out);
            return out.toByteArray();
        }
    }
}
