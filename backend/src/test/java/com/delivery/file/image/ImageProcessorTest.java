package com.delivery.file.image;

import com.delivery.file.vo.ProcessedImageVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 이미지 검증·리사이즈·JPEG 재저장(D5)을 DB 없이 확인한다.
 */
class ImageProcessorTest {

    private final ImageProcessor imageProcessor = new ImageProcessor();

    @Test
    void process_textFileRenamedToJpg_rejectedByContent() {
        MockMultipartFile fake = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "이건 이미지가 아니에요".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> imageProcessor.process(fake))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_FILE_TYPE);
    }

    @Test
    void process_emptyFile_rejected() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> imageProcessor.process(empty))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_FILE_TYPE);
    }

    @Test
    void process_largePng_resizedToLongSide1280_andReencodedAsJpeg() throws IOException {
        BufferedImage original = new BufferedImage(3000, 2000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = original.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 3000, 2000);
        g.dispose();
        MockMultipartFile file = toMultipart(original, "png", "store.png", "image/png");

        ProcessedImageVo processed = imageProcessor.process(file);

        assertThat(processed.contentType()).isEqualTo("image/jpeg");
        BufferedImage result = ImageIO.read(new ByteArrayInputStream(processed.bytes()));
        assertThat(Math.max(result.getWidth(), result.getHeight())).isEqualTo(1280);
        // 가로세로 비율(3:2)이 유지돼야 한다
        assertThat(result.getWidth()).isEqualTo(1280);
        assertThat(result.getHeight()).isEqualTo(853);
    }

    @Test
    void process_hugeResolution_rejectedBeforeDecoding() throws IOException {
        // 1비트 이미지라 메모리는 작지만 헤더상 4,800만 화소 — 디코딩 전에 거부돼야 한다
        BufferedImage huge = new BufferedImage(8000, 6000, BufferedImage.TYPE_BYTE_BINARY);
        MockMultipartFile file = toMultipart(huge, "png", "huge.png", "image/png");

        assertThatThrownBy(() -> imageProcessor.process(file))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TOO_LARGE);
    }

    @Test
    void process_smallImage_notUpscaled() throws IOException {
        BufferedImage original = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
        MockMultipartFile file = toMultipart(original, "png", "small.png", "image/png");

        ProcessedImageVo processed = imageProcessor.process(file);

        BufferedImage result = ImageIO.read(new ByteArrayInputStream(processed.bytes()));
        assertThat(result.getWidth()).isEqualTo(200);
        assertThat(result.getHeight()).isEqualTo(100);
    }

    @Test
    void process_transparentPng_flattenedOntoWhiteBackground_noBlackArtifacts() throws IOException {
        BufferedImage transparent = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        // 완전 투명(알파 0) — 흰 배경 위에 그리면 결과는 흰색이어야 한다
        MockMultipartFile file = toMultipart(transparent, "png", "logo.png", "image/png");

        ProcessedImageVo processed = imageProcessor.process(file);

        BufferedImage result = ImageIO.read(new ByteArrayInputStream(processed.bytes()));
        int rgb = result.getRGB(0, 0);
        int r = (rgb >> 16) & 0xFF;
        int gChannel = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        // JPEG 손실 압축 오차를 감안해 흰색에 가까운지만 확인한다 (검은 배경이면 0에 가까움)
        assertThat(r).isGreaterThan(240);
        assertThat(gChannel).isGreaterThan(240);
        assertThat(b).isGreaterThan(240);
    }

    @Test
    void process_jpegWithExifSegment_outputHasNoExifMarker() throws IOException {
        BufferedImage original = new BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = original.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 50, 50);
        g.dispose();
        byte[] plainJpeg = toBytes(original, "jpg");
        byte[] withExif = injectFakeExifSegment(plainJpeg);
        // 주입한 바이트가 실제로 디코딩 가능한(원본에 APP1이 끼어든) JPEG인지 먼저 확인한다
        assertThat(ImageIO.read(new ByteArrayInputStream(withExif))).isNotNull();
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", withExif);

        ProcessedImageVo processed = imageProcessor.process(file);

        String outputAsLatin1 = new String(processed.bytes(), StandardCharsets.ISO_8859_1);
        assertThat(outputAsLatin1).doesNotContain("Exif");
    }

    @Test
    void webpReader_registeredByTwelveMonkeysPlugin() {
        // 실제 webp 바이트를 손으로 만들기 어려워 디코딩까지는 확인하지 못한다 — 플러그인이 ImageIO에
        // 등록됐는지(의존성 배선이 됐는지)만 확인한다
        Iterator<javax.imageio.ImageReader> readers = ImageIO.getImageReadersByFormatName("webp");
        assertThat(readers.hasNext()).isTrue();
    }

    private MockMultipartFile toMultipart(BufferedImage image, String format, String filename, String contentType)
            throws IOException {
        return new MockMultipartFile("file", filename, contentType, toBytes(image, format));
    }

    private byte[] toBytes(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    /** SOI(FFD8) 바로 뒤에 더미 EXIF(APP1) 세그먼트를 끼워 넣는다. */
    private byte[] injectFakeExifSegment(byte[] jpeg) throws IOException {
        byte[] exifPayload = "Exif\u0000\u0000fake-exif-data".getBytes(StandardCharsets.ISO_8859_1);
        int segmentLength = exifPayload.length + 2;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2); // SOI
        out.write(0xFF);
        out.write(0xE1); // APP1
        out.write((segmentLength >> 8) & 0xFF);
        out.write(segmentLength & 0xFF);
        out.write(exifPayload);
        out.write(jpeg, 2, jpeg.length - 2); // 나머지 원본(두 번째 SOI 바이트 이후)
        return out.toByteArray();
    }
}
