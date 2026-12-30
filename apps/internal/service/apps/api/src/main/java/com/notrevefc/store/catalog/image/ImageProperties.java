package com.notrevefc.store.catalog.image;

import java.nio.file.Path;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param directory 상품 이미지를 저장할 폴더 */
@Validated
@ConfigurationProperties("store.images")
public record ImageProperties(@NotNull Path directory) {

    public ImageProperties {
        directory = directory == null ? null : directory.toAbsolutePath().normalize();
    }
}
