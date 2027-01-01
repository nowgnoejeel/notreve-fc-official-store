package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.catalog.image.ImageProperties;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class ProductImageTest {

    private static final String PRODUCTS = "/api/admin/products";
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    ImageProperties properties;

    @LocalServerPort
    int port;

    private Session session;
    private long productId;

    @BeforeEach
    void 이미지를_비우고_상품을_등록한다() throws Exception {
        StoreTables.clear(jdbc);
        for (Path file : files()) {
            Files.delete(file);
        }
        session = testLogin.loginOnly(Role.ADMIN);
        productId = createdProductId();
    }

    @ParameterizedTest
    @CsvSource({"png, image/png", "jpg, image/jpeg"})
    void 올린_이미지를_로그인_없이_볼_수_있다(String format, String contentType) throws Exception {
        byte[] image = image(format, 10, 10);

        String url = JsonPath.read(body(upload(image).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.url").value(matchesPattern("/images/[0-9a-f-]{36}\\." + format)))), "$.url");

        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(content().contentType(contentType))
                .andExpect(content().bytes(image));
        product(productId).andExpect(jsonPath("$.images[*].url").value(contains(url)));
    }

    @Test
    void 이미지가_아닌_파일은_거절한다() throws Exception {
        byte[] png = image("png", 10, 10);
        for (byte[] file : List.of(
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8),
                "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(StandardCharsets.UTF_8),
                image("gif", 10, 10),
                Arrays.copyOf(png, 12),
                new byte[0])) {
            upload(file).andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("IMAGE_INVALID"));
        }
        assertThat(files()).isEmpty();
    }

    @Test
    void 가로세로는_4000픽셀까지다() throws Exception {
        upload(image("png", 4000, 1)).andExpect(status().isCreated());
        upload(image("png", 1, 4000)).andExpect(status().isCreated());
        for (byte[] file : List.of(image("png", 4001, 1), image("png", 1, 4001))) {
            upload(file).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IMAGE_INVALID"));
        }
    }

    /** 용량은 서버가 요청을 읽을 때 검사하므로 실제 HTTP로 보낸다. */
    @Test
    void 용량은_5MB까지다() throws Exception {
        byte[] png = image("png", 10, 10);

        assertThat(uploadOverHttp(Arrays.copyOf(png, MAX_BYTES)).statusCode()).isEqualTo(201);
        for (int size : List.of(MAX_BYTES + 1, 12 * 1024 * 1024)) {
            HttpResponse<String> response = uploadOverHttp(Arrays.copyOf(png, size));
            assertThat(response.statusCode()).isEqualTo(413);
            assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("FILE_TOO_LARGE");
        }
        assertThat(files()).hasSize(1);
    }

    @Test
    void 파일을_빠뜨리면_입력_오류다() throws Exception {
        mvc.perform(multipart(images()).with(csrfCookie()).cookie(session.cookie()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    /** 서버가 요청 형식을 해석하다 실패하는 경우라 실제 HTTP로 보낸다. */
    @ParameterizedTest
    @ValueSource(strings = {"multipart/form-data", "multipart/form-data; boundary=test-boundary"})
    void 형식이_깨진_업로드는_입력_오류다(String contentType) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + images()))
                .header("Content-Type", contentType)
                .header("Cookie", "XSRF-TOKEN=token; SESSION=" + session.cookie().getValue())
                .header("X-XSRF-TOKEN", "token")
                .POST(HttpRequest.BodyPublishers.ofString("--test-boundary\r\nContent-Disposition: form-data; name="))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("INVALID_INPUT");
    }

    @Test
    void 아홉_번째_이미지는_거절한다() throws Exception {
        byte[] png = image("png", 10, 10);
        for (int i = 0; i < 7; i++) {
            upload(png).andExpect(status().isCreated());
        }

        List<Integer> statuses = Concurrently.send(3, () -> upload(png));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(2);
        upload(png).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("IMAGE_LIMIT_EXCEEDED"));
        product(productId).andExpect(jsonPath("$.images.length()").value(8));
        assertThat(files()).hasSize(8);
    }

    @Test
    void 이미지_순서를_바꾼다() throws Exception {
        long first = uploadedId();
        long second = uploadedId();
        long third = uploadedId();
        product(productId)
                .andExpect(jsonPath("$.images[*].id").value(contains((int) first, (int) second, (int) third)));

        order(third, first, second).andExpect(status().isNoContent());
        product(productId)
                .andExpect(jsonPath("$.images[*].id").value(contains((int) third, (int) first, (int) second)));

        long fourth = uploadedId();
        product(productId).andExpect(jsonPath("$.images[3].id").value(fourth));
    }

    @Test
    void 잘못된_이미지_순서는_거절한다() throws Exception {
        long first = uploadedId();
        long second = uploadedId();

        for (ResultActions result : List.of(
                order(first), order(first, first), order(first, second, second), order(first, 999_999))) {
            result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IMAGE_ORDER_INVALID"));
        }
        send(put(images() + "/order"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(contains("imageIds")));
        product(productId).andExpect(jsonPath("$.images[*].id").value(contains((int) first, (int) second)));
    }

    @Test
    void 이미지를_지우면_파일도_지운다() throws Exception {
        long id = uploadedId();
        String url = JsonPath.read(body(product(productId)), "$.images[0].url");

        remove(productId, id).andExpect(status().isNoContent());

        product(productId).andExpect(jsonPath("$.images.length()").value(0));
        mvc.perform(get(url)).andExpect(status().isNotFound());
        assertThat(files()).isEmpty();
    }

    @Test
    void 다른_상품의_이미지는_지울_수_없다() throws Exception {
        long id = uploadedId();

        remove(createdProductId(), id).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("IMAGE_NOT_FOUND"));
        assertThat(files()).hasSize(1);
    }

    @Test
    void 없는_상품에_올리면_파일을_남기지_않는다() throws Exception {
        productId = 999_999;

        upload(image("png", 10, 10)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        order(1).andExpect(status().isNotFound());
        remove(productId, 1).andExpect(status().isNotFound());
        assertThat(files()).isEmpty();
    }

    @Test
    void 이미지가_없으면_판매할_수_없다() throws Exception {
        changeStatus("ON_SALE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMAGE_REQUIRED"));

        uploadedId();
        changeStatus("ON_SALE").andExpect(status().isOk());
    }

    @Test
    void 판매_중인_상품의_마지막_이미지는_지울_수_없다() throws Exception {
        long first = uploadedId();
        long second = uploadedId();
        changeStatus("ON_SALE").andExpect(status().isOk());

        remove(productId, first).andExpect(status().isNoContent());
        remove(productId, second).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMAGE_REQUIRED"));
        assertThat(files()).hasSize(1);

        changeStatus("STOPPED").andExpect(status().isOk());
        remove(productId, second).andExpect(status().isNoContent());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/images/..%2Fsecret.txt", "/images/%2e%2e/secret.txt", "/images/../secret.txt", "/images/"})
    void 저장_폴더_밖의_파일은_볼_수_없다(String path) throws Exception {
        Path secret = properties.directory().resolveSibling("secret.txt");
        Files.writeString(secret, "secret");

        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isGreaterThanOrEqualTo(400).isLessThan(500);
        assertThat(response.body()).isNotEqualTo("secret");
    }

    @Test
    void 고객은_이미지를_올릴_수_없다() throws Exception {
        session = testLogin.loginOnly(Role.CUSTOMER);

        upload(image("png", 10, 10)).andExpect(status().isForbidden());
        assertThat(files()).isEmpty();
    }

    private static byte[] image(String format, int width, int height) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertThat(ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, output))
                .isTrue();
        return output.toByteArray();
    }

    private List<Path> files() throws IOException {
        try (Stream<Path> files = Files.list(properties.directory())) {
            return files.toList();
        }
    }

    private String images() {
        return PRODUCTS + "/" + productId + "/images";
    }

    /** 내용과 관계없이 이름과 형식은 늘 PNG라고 보낸다. */
    private ResultActions upload(byte[] content) throws Exception {
        return mvc.perform(multipart(images()).file(new MockMultipartFile("file", "a.png", "image/png", content))
                .with(csrfCookie()).cookie(session.cookie()));
    }

    private long uploadedId() throws Exception {
        return JsonPath.<Number>read(
                body(upload(image("png", 10, 10)).andExpect(status().isCreated())), "$.id").longValue();
    }

    private HttpResponse<String> uploadOverHttp(byte[] content) throws Exception {
        String boundary = "test-boundary";
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(content);
        body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + images()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Cookie", "XSRF-TOKEN=token; SESSION=" + session.cookie().getValue())
                .header("X-XSRF-TOKEN", "token")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
        return HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }

    private ResultActions order(long... imageIds) throws Exception {
        return send(put(images() + "/order"), """
                {"imageIds": %s}
                """.formatted(Arrays.toString(imageIds)));
    }

    private ResultActions remove(long productId, long imageId) throws Exception {
        return mvc.perform(delete(PRODUCTS + "/" + productId + "/images/" + imageId)
                .with(csrfCookie()).cookie(session.cookie()));
    }

    private ResultActions changeStatus(String status) throws Exception {
        return send(put(PRODUCTS + "/" + productId + "/status"), """
                {"status": "%s"}
                """.formatted(status));
    }

    private ResultActions product(long id) throws Exception {
        return mvc.perform(get(PRODUCTS + "/" + id).cookie(session.cookie()));
    }

    private long createdProductId() throws Exception {
        return JsonPath.<Number>read(body(send(post(PRODUCTS), """
                {"name": "머플러", "description": "머플러", "price": 1500, "categoryId": 16, "clearance": false,
                 "sizes": ["ONE_SIZE"]}
                """).andExpect(status().isCreated())), "$.id").longValue();
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
