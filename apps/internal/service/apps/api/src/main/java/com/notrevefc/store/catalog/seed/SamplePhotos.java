package com.notrevefc.store.catalog.seed;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 저장소에 올리지 않은 상품 사진. 사진이 있는 컴퓨터에서만 예시 상품에 쓴다. */
record SamplePhotos(Path directory) {

    /** 상품에서 보여줄 순서. 마킹 미리보기용 뒷면({@code back-for-number})은 상품 사진이 아니므로 뺀다. */
    private static final List<String> VIEWS = List.of("thumbnail", "front", "back", "emblem", "neckline",
            "back-neckline", "side", "waistband");

    /** @return {@code 폴더/상품/상품-모습.png} 중 있는 사진. 없으면 빈 목록 */
    List<byte[]> of(String product) {
        return VIEWS.stream()
                .map(view -> directory.resolve(product).resolve(product + "-" + view + ".png"))
                .filter(Files::isRegularFile)
                .map(SamplePhotos::read)
                .toList();
    }

    private static byte[] read(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
