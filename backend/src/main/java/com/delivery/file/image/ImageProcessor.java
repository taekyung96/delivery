package com.delivery.file.image;

import com.delivery.file.vo.ProcessedImageVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

/**
 * 업로드한 이미지를 검증하고(파일 내용 기준) 긴 변 1280px 이하로 줄여 JPEG(품질 0.85)로 다시 저장한다 (D5).
 * 다시 그려서 인코딩하므로 원본 메타데이터(EXIF 등)는 결과물에 남지 않는다. WebP 읽기는 TwelveMonkeys
 * imageio-webp(읽기 전용) 플러그인이 맡는다 — 쓰기는 지원하지 않아 결과는 항상 JPEG로 통일한다.
 */
@Component
public class ImageProcessor {

    private static final Set<String> ALLOWED_FORMATS = Set.of("jpeg", "png", "webp");
    private static final int MAX_LONG_SIDE = 1280;
    /** 사진 1장의 크기 한도. */
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    /** 디코딩을 허용하는 최대 화소 수 (약 4000만 화소 — 휴대폰 사진 최대 크기 수준). */
    private static final long MAX_PIXELS = 40_000_000L;
    private static final float JPEG_QUALITY = 0.85f;
    private static final String JPEG_CONTENT_TYPE = "image/jpeg";

    /**
     * @throws BusinessException INVALID_FILE_TYPE — 파일이 없거나, 내용으로 형식을 판별할 수 없거나,
     *                            jpg·png·webp가 아니거나, 이미지가 손상됐을 때
     * @throws BusinessException FILE_TOO_LARGE — 화소 수가 MAX_PIXELS를 넘을 때 (디코딩 전에 거부)
     */
    public ProcessedImageVo process(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, "5MB 이하 사진만 올릴 수 있어요");
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(file.getInputStream())) {
            if (iis == null) {
                throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis);
                // 확장자·Content-Type이 아니라 리더가 실제로 판별한 형식으로 검사한다 (ADR 0008)
                if (!ALLOWED_FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))) {
                    throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
                }
                // 용량이 작아도 해상도가 극단적이면 디코딩 중 메모리가 바닥나므로, 헤더의 크기만 먼저 읽어 막는다
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new BusinessException(ErrorCode.FILE_TOO_LARGE, "사진 해상도가 너무 커요. 4,000만 화소 이하로 올려 주세요");
                }
                BufferedImage original = reader.read(0);
                // 알파(PNG 투명)를 먼저 흰 배경으로 지운 다음 리사이즈해야, 리사이즈 중에 검은 배경이
                // 섞이지 않는다
                BufferedImage flattened = flattenAlpha(original);
                BufferedImage resized = resizeIfNeeded(flattened);
                return new ProcessedImageVo(encodeJpeg(resized), JPEG_CONTENT_TYPE);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }
    }

    /** 긴 변이 1280px을 넘을 때만 줄인다. 작은 이미지를 키우지 않는다. */
    private BufferedImage resizeIfNeeded(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int longSide = Math.max(width, height);
        if (longSide <= MAX_LONG_SIDE) {
            return image;
        }
        double scale = (double) MAX_LONG_SIDE / longSide;
        int newWidth = Math.max(1, (int) Math.round(width * scale));
        int newHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, newWidth, newHeight, null);
        g.dispose();
        return scaled;
    }

    /** 투명(PNG 알파)이 있으면 흰 배경 위에 그려 JPEG로 안전하게 저장할 수 있게 한다. */
    private BufferedImage flattenAlpha(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return image;
        }
        BufferedImage flattened = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = flattened.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return flattened;
    }

    private byte[] encodeJpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        try {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
                writer.setOutput(ios);
                // 메타데이터를 null로 새로 쓰므로 원본의 EXIF 등은 결과에 남지 않는다
                writer.write(null, new IIOImage(image, null, null), param);
            }
            return out.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
