package com.yupi.yupicturebackend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import jakarta.annotation.Resource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PictureControllerAutoFillTest {

    @Resource
    private MockMvc mockMvc;
    private final ObjectMapper om = new ObjectMapper();

    @Test
    void nonAdmin_forbidden() throws Exception {
        mockMvc.perform(post("/picture/auto_fill/auto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(new AutoFillRequest())))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    org.junit.jupiter.api.Assertions.assertTrue(body.contains("code"),
                            "response body should contain the standard BaseResponse 'code' field: " + body);
                    org.junit.jupiter.api.Assertions.assertFalse(body.contains("\"code\":0"),
                            "non-admin must not receive code=0 (success): " + body);
                });
    }
}
