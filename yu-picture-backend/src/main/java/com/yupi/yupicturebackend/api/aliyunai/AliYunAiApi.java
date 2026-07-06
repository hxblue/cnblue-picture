package com.yupi.yupicturebackend.api.aliyunai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.yupi.yupicturebackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.yupi.yupicturebackend.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class AliYunAiApi {
    // 读取配置文件
    @Value("${aliYunAi.apiKey}")
    private String apiKey;

    private static final String VL_CHAT_URL =
            "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    private static final String VL_MODEL_DEFAULT = "qwen3.7-plus";
    private static final int VL_TIMEOUT_MS = 90000;

    // 创建任务地址
    public static final String CREATE_OUT_PAINTING_TASK_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/image2image/out-painting";

    // 查询任务状态
    public static final String GET_OUT_PAINTING_TASK_URL = "https://dashscope.aliyuncs.com/api/v1/tasks/%s";

    /**
     * 创建任务
     *
     * @param createOutPaintingTaskRequest
     * @return
     */
    public CreateOutPaintingTaskResponse createOutPaintingTask(CreateOutPaintingTaskRequest createOutPaintingTaskRequest) {
        if (createOutPaintingTaskRequest == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "扩图参数为空");
        }
        // 发送请求
        HttpRequest httpRequest = HttpRequest.post(CREATE_OUT_PAINTING_TASK_URL)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                // 必须开启异步处理，设置为enable。
                .header("X-DashScope-Async", "enable")
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(createOutPaintingTaskRequest));
        try (HttpResponse httpResponse = httpRequest.execute()) {
            if (!httpResponse.isOk()) {
                String responseBody = httpResponse.body();
                log.error("AI 扩图请求异常，status：{}，response：{}", httpResponse.getStatus(), responseBody);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, getAliYunErrorMessage(responseBody, "AI 扩图失败"));
            }
            CreateOutPaintingTaskResponse response = JSONUtil.toBean(httpResponse.body(), CreateOutPaintingTaskResponse.class);
            String errorCode = response.getCode();
            if (StrUtil.isNotBlank(errorCode)) {
                String errorMessage = response.getMessage();
                log.error("AI 扩图失败，errorCode:{}, errorMessage:{}", errorCode, errorMessage);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, formatAliYunErrorMessage(errorCode, errorMessage, "AI 扩图接口响应异常"));
            }
            return response;
        }
    }

    /**
     * 查询创建的任务
     *
     * @param taskId
     * @return
     */
    public GetOutPaintingTaskResponse getOutPaintingTask(String taskId) {
        if (StrUtil.isBlank(taskId)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "任务 id 不能为空");
        }
        try (HttpResponse httpResponse = HttpRequest.get(String.format(GET_OUT_PAINTING_TASK_URL, taskId))
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .execute()) {
            if (!httpResponse.isOk()) {
                String responseBody = httpResponse.body();
                log.error("获取 AI 扩图任务失败，status：{}，response：{}", httpResponse.getStatus(), responseBody);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, getAliYunErrorMessage(responseBody, "获取 AI 扩图任务失败"));
            }
            return JSONUtil.toBean(httpResponse.body(), GetOutPaintingTaskResponse.class);
        }
    }

    private String getAliYunErrorMessage(String responseBody, String defaultMessage) {
        if (!JSONUtil.isTypeJSON(responseBody)) {
            return defaultMessage;
        }
        String errorCode = JSONUtil.parseObj(responseBody).getStr("code");
        String errorMessage = JSONUtil.parseObj(responseBody).getStr("message");
        return formatAliYunErrorMessage(errorCode, errorMessage, defaultMessage);
    }

    private String formatAliYunErrorMessage(String errorCode, String errorMessage, String defaultMessage) {
        if (StrUtil.isBlank(errorMessage)) {
            return defaultMessage;
        }
        return StrUtil.isBlank(errorCode)
                ? errorMessage
                : String.format("%s（%s）", errorMessage, errorCode);
    }

    /**
     * 多模态 chat（OpenAI 兼容格式）。
     * <p>前置：imageUrl 公网可达（本项目 picture.url 已是 COS 公有链接）。
     * <p>异常三条路径（HTTP / unmarshal / business code）均转为 AI_AUTO_FILL_ERROR
     * + 固定中文降级文案 "AI 服务暂时不可用，请手动填写"。
     */
    public QwenVlChatResponse chatWithVision(String imageUrl, String userPrompt) {
        if (StrUtil.hasBlank(imageUrl, userPrompt)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "imageUrl / prompt 不能为空");
        }
        // OpenAI 兼容请求体
        String jsonBody = buildOpenAiMultiModalBody(imageUrl, userPrompt);
        String body;
        try {
            body = HttpRequest.post(VL_CHAT_URL)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(jsonBody)
                    .timeout(VL_TIMEOUT_MS)
                    .execute()
                    .body();
        } catch (Exception e) {
            log.error("Qwen-VL HttpRequest failed: imageUrl={}, err={}", imageUrl, e.toString());
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 服务暂时不可用，请手动填写");
        }
        log.info("Qwen-VL req sent, imageUrl={}, bodyLens={}", imageUrl, body == null ? -1 : body.length());
        return parseOpenAiMultiModalResponse(body, imageUrl);
    }

    /**
     * 构造 OpenAI-兼容多模态 chat body。
     * <pre>{@code
     * {
     *   "model": "...",
     *   "messages": [
     *     {
     *       "role": "user",
     *       "content": [
     *         {"type":"image_url","image_url":{"url":"https://..."}},
     *         {"type":"text","text":"..."}
     *       ]
     *     }
     *   ]
     * }
     * }</pre>
     */
    private String buildOpenAiMultiModalBody(String imageUrl, String userPrompt) {
        // 用 JSONObject 直接拼，避免手写完整 POJO
        cn.hutool.json.JSONObject imagePart = new cn.hutool.json.JSONObject()
                .set("type", "image_url")
                .set("image_url", new cn.hutool.json.JSONObject().set("url", imageUrl));
        cn.hutool.json.JSONObject textPart = new cn.hutool.json.JSONObject()
                .set("type", "text")
                .set("text", userPrompt);
        cn.hutool.json.JSONObject userMessage = new cn.hutool.json.JSONObject()
                .set("role", "user")
                .set("content", List.of(imagePart, textPart));
        cn.hutool.json.JSONObject root = new cn.hutool.json.JSONObject()
                .set("model", VL_MODEL_DEFAULT)
                .set("messages", List.of(userMessage));
        return root.toStringPretty();
    }

    /**
     * 解析 OpenAI-兼容多模态 chat 响应 → {@link QwenVlChatResponse}。
     * <p>响应 shape:
     * <pre>{@code
     * {
     *   "choices":[{"message":{"role":"assistant","content":"..."}}],
     *   "usage":{"input_tokens":123,"output_tokens":45},
     *   "request_id":"..."
     * }
     * }</pre>
     * business-error shape:
     * <pre>{@code
     * {"code":"...","message":"...","request_id":"..."}
     * }</pre>
     */
    private QwenVlChatResponse parseOpenAiMultiModalResponse(String body, String imageUrl) {
        if (StrUtil.isBlank(body)) {
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 服务暂时不可用，请手动填写");
        }
        cn.hutool.json.JSONObject obj;
        try {
            obj = JSONUtil.parseObj(body);
        } catch (Exception e) {
            log.error("Qwen-VL unmarshal failed: imageUrl={}, body={}", imageUrl, body);
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 返回无法解析，请手动填写");
        }
        // business error
        if (obj.getStr("code") != null) {
            log.error("Qwen-VL business error: code={}, msg={}, bodyLens={}",
                    obj.getStr("code"), obj.getStr("message"), body.length());
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 服务暂时不可用，请手动填写");
        }
        // success → 组装 QwenVlChatResponse
        String text = extractChoicesText(obj);
        if (text == null) {
            log.error("Qwen-VL empty choices: imageUrl={}, bodyLens={}", imageUrl, body.length());
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 服务暂时不可用，请手动填写");
        }
        QwenVlChatResponse resp = new QwenVlChatResponse();
        QwenVlChatResponse.Output out = new QwenVlChatResponse.Output();
        QwenVlChatResponse.Choice choice = new QwenVlChatResponse.Choice();
        QwenVlChatResponse.Message msg = new QwenVlChatResponse.Message();
        QwenVlChatResponse.ContentItem item = new QwenVlChatResponse.ContentItem();
        item.setText(text);
        msg.setContent(List.of(item));
        choice.setMessage(msg);
        out.setChoices(List.of(choice));
        resp.setOutput(out);
        QwenVlChatResponse.UsageToken usage = new QwenVlChatResponse.UsageToken();
        cn.hutool.json.JSONObject usageObj = obj.getJSONObject("usage");
        if (usageObj != null) {
            usage.setInputTokens(usageObj.getInt("input_tokens"));
            usage.setOutputTokens(usageObj.getInt("output_tokens"));
            resp.setUsage(usage);
        }
        resp.setRequestId(obj.getStr("request_id"));
        return resp;
    }

    /**
     * 解析 OpenAI 兼容 multi choices → 首条 assistant text 内容。
     */
    private String extractChoicesText(cn.hutool.json.JSONObject obj) {
        cn.hutool.json.JSONArray choices = obj.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) return null;
        cn.hutool.json.JSONObject first = choices.getJSONObject(0);
        // OpenAI standard: choices[0].message.content (string)
        if (first.containsKey("message")) {
            return first.getJSONObject("message").getStr("content");
        }
        // Some models return choices[0].text (older format)
        if (first.containsKey("text")) {
            return first.getStr("text");
        }
        return null;
    }
}
