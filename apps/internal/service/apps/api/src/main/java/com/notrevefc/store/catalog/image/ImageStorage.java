package com.notrevefc.store.catalog.image;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.common.BusinessException;
import org.springframework.stereotype.Component;

/** 상품 이미지를 서버 디스크에 저장한다. */
@Component
public class ImageStorage {

    static final String URL_PATH = "/images/";

    private static final int MAX_PIXELS_PER_SIDE = 4_000;

    private final Path directory;

    ImageStorage(ImageProperties properties) throws IOException {
        this.directory = Files.createDirectories(properties.directory());
    }

    public static String urlOf(String fileName) {
        return URL_PATH + fileName;
    }

    /**
     * 파일의 형식은 이름이나 요청 헤더가 아닌 내용으로 판단한다.
     *
     * @return 새로 정한 파일 이름
     */
    public String store(byte[] content) {
        String fileName = UUID.randomUUID() + "." + extensionOf(content);
        Path file = directory.resolve(fileName);
        try {
            Files.write(file, content);
        } catch (IOException exception) {
            delete(fileName);
            throw new UncheckedIOException(exception);
        }
        return fileName;
    }

    public void delete(String fileName) {
        try {
            Files.deleteIfExists(directory.resolve(fileName));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** 큰 이미지가 메모리를 차지하지 않도록 형식과 크기가 적힌 머리 부분만 읽는다. */
    private static String extensionOf(byte[] content) {
        try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw invalidImage();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (reader.getWidth(0) > MAX_PIXELS_PER_SIDE || reader.getHeight(0) > MAX_PIXELS_PER_SIDE) {
                    throw invalidImage();
                }
                return switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "png" -> "png";
                    case "jpeg", "jpg" -> "jpg";
                    default -> throw invalidImage();
                };
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw invalidImage();
        }
    }

    private static BusinessException invalidImage() {
        return new BusinessException(CatalogErrorCode.IMAGE_INVALID);
    }
}
