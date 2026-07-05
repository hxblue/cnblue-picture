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
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatRequest;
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
            "https://dashscope.aliyuncs.com/api/v1/services/aigc/vlml-generation";
    private static final String VL_MODEL_DEFAULT = "qwen-vl-max-latest";
    private static final int VL_TIMEOUT_MS = 8000;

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
     * Qwen-VL 多模态 chat：传图片 URL + prompt → 拿回 text。
     * 前置：imageUrl 公网可达（本项目 picture.url 已是 COS 公有链接）。
     * 异常：Hutool HttpRequest 抛任何 Exception / DashScope 返回 code 非空 / output.text 为空
     *       → 均转为 {@link BusinessException}(AI_AUTO_FILL_ERROR)，细节记入 log.error。
     */
    public QwenVlChatResponse chatWithVision(String imageUrl, String userPrompt) {
        if (StrUtil.hasBlank(imageUrl, userPrompt)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "imageUrl / prompt 不能为空");
        }
        QwenVlChatRequest req = QwenVlChatRequest.builder()
                .model(VL_MODEL_DEFAULT)
                .input(QwenVlChatRequest.Input.builder()
                        .messages(List.of(QwenVlChatRequest.userMessage(imageUrl, userPrompt)))
                        .build())
                .build();
        String jsonBody;
        String body;
        try {
            jsonBody = JSONUtil.toJsonStr(req);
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
        QwenVlChatResponse resp;
        try {
            resp = JSONUtil.toBean(body, QwenVlChatResponse.class);
        } catch (Exception e) {
            log.error("Qwen-VL unmarshal failed, body={}", body);
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 返回无法解析，请手动填写");
        }
        if (StrUtil.isNotBlank(resp.getCode()) || resp.firstText() == null) {
            log.error("Qwen-VL business error: code={}, msg={}, bodyLens={}",
                    resp.getCode(), resp.getMessage(), body == null ? -1 : body.length());
            String detail = StrUtil.blankToDefault(resp.getMessage(), "AI 服务返回异常");
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, detail);
        }
        return resp;
    }
}
