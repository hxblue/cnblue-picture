package com.yupi.yupicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class QwenVlChatResponse {

    @Alias("output")
    private Output output;

    @Alias("usage")
    private UsageToken usage;

    @Alias("request_id")
    private String requestId;

    @Alias("code")
    private String code;

    @Alias("message")
    private String message;

    @Data
    public static class Output {
        @Alias("choices")
        private List<Choice> choices;
    }

    @Data
    public static class Choice {
        @Alias("message")
        private Message message;
    }

    @Data
    public static class Message {
        @Alias("role")
        private String role;
        @Alias("content")
        private List<ContentItem> content;
    }

    @Data
    public static class ContentItem {
        @Alias("text")
        private String text;
    }

    @Data
    public static class UsageToken {
        @Alias("input_tokens")
        private Integer inputTokens;
        @Alias("output_tokens")
        private Integer outputTokens;
    }

    /**
     * 便捷：提取首条 assistant 的 text content。
     * 任意中间节点为 null 时返回 null。
     */
    public String firstText() {
        if (output == null || output.choices == null || output.choices.isEmpty()) return null;
        Message msg = output.choices.get(0).message;
        if (msg == null || msg.content == null || msg.content.isEmpty()) return null;
        return msg.content.get(0).text;
    }
}
