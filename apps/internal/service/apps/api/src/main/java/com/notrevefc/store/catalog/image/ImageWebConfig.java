package com.notrevefc.store.catalog.image;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 저장한 이미지를 로그인 없이 볼 수 있게 한다. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ImageProperties.class)
class ImageWebConfig implements WebMvcConfigurer {

    private final ImageProperties properties;

    ImageWebConfig(ImageProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 경로가 /로 끝나야 폴더로 다룬다.
        registry.addResourceHandler(ImageStorage.URL_PATH + "**")
                .addResourceLocations(new FileSystemResource(properties.directory() + "/"));
    }
}
