package com.yupi.yupicturebackend.config;

import com.yupi.cnbluepicture.infrastructure.config.HttpRequestWrapperFilter;
import com.yupi.cnbluepicture.infrastructure.config.RequestWrapper;
import jakarta.servlet.ServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestWrapperTest {

    @Test
    void bodyCanBeReadRepeatedlyWithUtf8() throws Exception {
        String body = "{\"name\":\"中文图片\"}";
        MockHttpServletRequest request = jsonRequest(body);

        RequestWrapper wrapper = new RequestWrapper(request);

        assertEquals(body, wrapper.getReader().readLine());
        assertEquals(body, wrapper.getReader().readLine());
        assertEquals(body, wrapper.getBody());
        var inputStream = wrapper.getInputStream();
        assertTrue(inputStream.isReady());
        inputStream.readAllBytes();
        assertTrue(inputStream.isFinished());
    }

    @Test
    void filterWrapsJsonContentTypeWithCharset() throws Exception {
        MockHttpServletRequest request = jsonRequest("{}");
        AtomicReference<ServletRequest> filteredRequest = new AtomicReference<>();

        new HttpRequestWrapperFilter().doFilter(
                request,
                new MockHttpServletResponse(),
                (req, res) -> filteredRequest.set(req)
        );

        assertInstanceOf(RequestWrapper.class, filteredRequest.get());
    }

    private MockHttpServletRequest jsonRequest(String body) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("application/json;charset=UTF-8");
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }
}
