package com.notrevefc.store;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.notrevefc.store.common.ErrorCode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.metadata.BeanDescriptor;
import jakarta.validation.metadata.ConstraintDescriptor;
import jakarta.validation.metadata.ContainerElementTypeDescriptor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.util.ClassUtils;

/** 화면은 백엔드의 문구를 그대로 보여주므로 화면과 같은 영어여야 한다. */
class UserMessageTest {

    private static final String HANGUL = "[가-힣]";

    @Test
    void 오류_문구에_한글이_없다() throws IOException {
        List<ErrorCode> errorCodes = storeClasses().filter(type -> type.isEnum())
                .filter(ErrorCode.class::isAssignableFrom)
                .flatMap(type -> Arrays.stream(type.getEnumConstants()))
                .map(ErrorCode.class::cast)
                .toList();

        assertThat(errorCodes).hasSizeGreaterThan(40)
                .allSatisfy(errorCode -> assertThat(errorCode.message()).doesNotContainPattern(HANGUL));
    }

    /** 문구를 정하지 않으면 서버의 언어에 따라 기본 문구가 달라지므로 직접 정했는지도 본다. */
    @Test
    void 검증_문구에_한글이_없다() throws IOException {
        List<String> messages = new ArrayList<>();
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            storeClasses().filter(Class::isRecord)
                    // 설정값의 오류는 사용자에게 보이지 않는다.
                    .filter(type -> !type.isAnnotationPresent(ConfigurationProperties.class))
                    .map(validator::getConstraintsForClass)
                    .forEach(bean -> collect(bean, messages));
        }

        assertThat(messages).hasSizeGreaterThan(80)
                .allSatisfy(message -> assertThat(message).doesNotContainPattern(HANGUL).doesNotStartWith("{"));
    }

    private static void collect(BeanDescriptor bean, List<String> messages) {
        collect(bean.getConstraintDescriptors(), messages);
        bean.getConstrainedProperties().forEach(property -> {
            collect(property.getConstraintDescriptors(), messages);
            property.getConstrainedContainerElementTypes().stream()
                    .map(ContainerElementTypeDescriptor::getConstraintDescriptors)
                    .forEach(constraints -> collect(constraints, messages));
        });
    }

    private static void collect(Set<ConstraintDescriptor<?>> constraints, List<String> messages) {
        constraints.stream().map(ConstraintDescriptor::getMessageTemplate).forEach(messages::add);
    }

    private static Stream<Class<?>> storeClasses() throws IOException {
        String root = "com/notrevefc/store/";
        return Arrays.stream(new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:" + root + "*/**/*.class"))
                .map(resource -> resource.getDescription().replace('\\', '/'))
                .filter(path -> !path.contains("/test/"))
                .map(path -> path.substring(path.indexOf(root), path.lastIndexOf(".class")).replace('/', '.'))
                .map(name -> ClassUtils.resolveClassName(name, UserMessageTest.class.getClassLoader()));
    }
}
