package com.yupi.yupicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.util.List;

/**
 * DashScope Qwen-VL 多模态 chat 请求体。
 * 字段命名：Java 端驼峰 + Hutool @Alias → DashScope 接口 snake_case。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QwenVlChatRequest {

    /** 模型名，默认 qwen-vl-max-latest */
    @Alias("model")
    private String model;

    @Alias("input")
    private Input input;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Input {
        @Alias("messages")
        private List<Message> messages;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        @Alias("role")
        private String role;
        @Alias("content")
        private List<ContentItem> content;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContentItem {
        @Alias("image")
        private String image;
        @Alias("text")
        private String text;
    }

    /**
     * 用户 message 工厂：image + text。
     */
    public static Message userMessage(String imageUrl, String text) {
        return Message.builder()
                .role("user")
                .content(List.of(
                        ContentItem.builder().image(imageUrl).build(),
                        ContentItem.builder().text(text).build()))
                .build();
    }
}
