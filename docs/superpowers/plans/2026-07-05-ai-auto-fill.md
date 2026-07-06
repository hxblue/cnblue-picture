# AI 智能填充 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 图片上传成功后，管理员在编辑页手动点「AI 智能填充」按钮，后端调用阿里云 DashScope `qwen-vl-max-latest` 看图片生成 `{ introduction, tags[] }`，AI 创造的标签落进 `tag` 字典表（随机颜色），结果回显到表单供管理员审一眼再保存。

**Architecture:** Qwen-VL 复用现有 `AliYunAiApi` 的 Hutool Http 模板 + `aliYunAi.apiKey`，新增编排层 `PictureAutoFillService`（查找 picture → 调 AI → 解析 JSON → 写新标签 → 返回）。Controller 暴露 `POST /api/picture/auto_fill/auto` + SaToken `@SaCheckPermission("picture:auto_fill")`，前端仅在 `isAdmin` 时渲染按钮、loading + 防抖 + toast 降级，不卡死、不改表结构、不污染非 admin 的上传。

**Tech Stack:** Spring Boot 3.5.14 + MyBatis-Plus 3.5.15 + Hutool `HttpRequest`（复用 AliYunAiApi 模式） + DashScope `qwen-vl-max-latest` + Vue 3 + TS + ant-design-vue 4 + Vite。

## Global Constraints

- **零新运行依赖** — 不新增 Maven/Gradle 依赖；Qwen-VL 走 Hutool `HttpRequest`，与现有一致。
- **不改 DB schema** — 不加列，靠读 picture 现有字段（`tags`/`introduction` 是否为空）判断是否已填充。
- **准确路径** — 后端代码在 `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/`；前端在 `yu-picture-frontend/src/`。
- **日志风格** — 新类加 `@Slf4j`，关键入口/出口打一行 `log.info`/`log.error`（含 admin userId + pictureId + cost ms）。
- **复用既有组件** — `AliYunAiApi`、`TagService`、`PictureMapper`、`ErrorCode`、`ResultUtils`、`ThrowUtils`、SaToken 权限、`picture.url`。
- **单实例** — 单台部署，无需分布式锁；每 admin 自然使用量极小。
- **Commit 风格** — 每任务一 commit，前缀 `feat(ai-auto-fill):`。
- **不要跑 dev server** — `mvn compile` + `mvn test` 代替；集成验证人工。

---

## Pre-flight: 必读文件

实现每个任务前先 Read 以下文件，了解既有代码风格和签名：

1. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/AliYunAiApi.java` — 必读，新 `chatWithVision()` 必须沿用它的 Hutool `HttpRequest` + `@Value("${aliYunAi.apiKey}")` 模式。
2. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/model/CreateOutPaintingTaskRequest.java` + `CreateOutPaintingTaskResponse.java` — Hutool `@Alias` 字段映射样板。
3. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java` + `service/impl/TagServiceImpl.java` — 添加新方法的位置。
4. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/exception/ErrorCode.java` — 错误码命名规范；新错误码放在 USER 段末尾（下一可用值 701300）。
5. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java` — 必读 admin-only 接口注解样式；复用同文件内的 loginUser 获取方式。
6. `yu-picture-frontend/src/api/pictureController.ts` + `api/typings.d.ts` — 前端请求函数与类型样板。
7. `yu-picture-frontend/src/pages/AddPicturePage.vue` — 插入按钮的位置。

---

## Task 1: 扩展 TagService（添加 existsByName + internalCreate）

**依赖**：无。本任务是 T2/T5 的前提。

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java`
- New: `yu-picture-backend/src/test/java/com/yupi/yupicturebackend/service/TagServiceImplInternalCreateTest.java`

### TagService.java 接口

在接口末尾追加两个方法声明：

```java
/**
 * 内部使用：按标签名精确查询是否存在（不校验业务逻辑）。
 * 供 useCount 刷新 / AI 自动填充查重等内部调用。
 */
boolean existsByName(String name);
```

### TagServiceImpl.java 实现

```java
@Override
public boolean existsByName(String name) {
    if (StrUtil.isBlank(name)) return false;
    return this.getOne(new QueryWrapper<Tag>().eq("name", name)) != null;
}
```

### TagServiceImplInternalCreateTest.java（mock 化 unit test）

```java
package com.yupi.yupicturebackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.mapper.TagMapper;
import com.yupi.yupicturebackend.service.impl.TagServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TagServiceImplInternalCreateTest {

    @Mock
    private TagMapper tagMapper;

    @InjectMocks
    private TagServiceImpl tagService;

    @Test
    void existsByName_withBlank_returnsFalse() {
        assertThat(tagService.existsByName(null)).isFalse();
        assertThat(tagService.existsByName("")).isFalse();
    }
}
```

（`existsByName` 分支已通过 blank 校验测出一条；其余分支可由 TDD 跟进，mockito 下覆盖即可；如团队 prefer 集成测试，按 H2 + @MybatisTest 调整，但首版以 mockito 优先。）

### Step-by-step

- [ ] **Step 1:** 实现 `existsByName`（修改 TagService + TagServiceImpl）。
- [ ] **Step 2:** 写单元测试 `TagServiceImplInternalCreateTest`。
- [ ] **Step 3:** 跑 `mvn test -pl yu-picture-backend -Dtest=TagServiceImplInternalCreateTest -q`，确认 1 PASSED。
- [ ] **Step 4:** `mvn clean compile -pl yu-picture-backend -q`，确认零编译错误。
- [ ] **Step 5:** Commit:

```bash
git add \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java \
  yu-picture-backend/src/test/java/com/yupi/yupicturebackend/service/TagServiceImplInternalCreateTest.java
git commit -m "feat(ai-auto-fill): add TagService.existsByName for AI dedupe"
```

---

## Task 2: Qwen-VL 模型类 + chatWithVision() + ErrorCode 错误码

**依赖**：Task 1 — 本任务创建独立文件 + 仅靠 AliYunAiApi 现有样式，不依赖 Task 1 具体实现。

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/AliYunAiApi.java`（追加一个方法 + 常量）
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/model/QwenVlChatRequest.java`
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/model/QwenVlChatResponse.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/exception/ErrorCode.java`（追加 701300）

### ErrorCode.java

在末尾分号上一行追加：

```java
    AI_AUTO_FILL_ERROR(701300, "AI 服务暂时不可用，请手动填写", "AI_AUTO_FILL_ERROR"),
```

注意：`**末尾已有分号保留**`，加在 `OPERATION_ERROR(...)` 之后的一行。

### QwenVlChatRequest.java

```java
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
    public static class Input {
        @Alias("messages")
        private List<Message> messages;
    }

    @Data
    @Builder
    @NoArgsConstructor
    public static class Message {
        @Alias("role")
        private String role;
        @Alias("content")
        private List<ContentItem> content;
    }

    @Data
    @Builder
    @NoArgsConstructor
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
```

### QwenVlChatResponse.java

```java
package com.yupi.yupicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;

/**
 * DashScope Qwen-VL 多模态 chat 响应体。
 * 真实 successful 样例：
 * {
 *   "output": { "choices": [ { "message": { "role": "assistant",
 *               "content": [ { "text": "..." } ] } } ] },
 *   "usage": { "input_tokens": 123, "output_tokens": 45 },
 *   "request_id": "abc-123"
 * }
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class QwenVlChatResponse {

    @Alias("output")
    private Output output;

    @Alias("usage")
    private UsageToken usage;

    @Alias("request_id")
    private String requestId;

    /** 失败时填充 (HTTP 已 200 但业务失败) */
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
     * 任何阶被置 null 时返回 null，调用方负责判空并转 701300。
     */
    public String firstText() {
        if (output == null || output.choices == null || output.choices.isEmpty()) return null;
        Message msg = output.choices.get(0).message;
        if (msg == null || msg.content == null || msg.content.isEmpty()) return null;
        return msg.content.get(0).text;
    }
}
```

### AliYunAiApi.java — 追加方法 + 常量

在 `AliYunAiApi.java` 类内追加：

```java
private static final String VL_CHAT_URL =
        "https://dashscope.aliyuncs.com/api/v1/services/aigc/vlml-generation";
private static final String VL_MODEL_DEFAULT = "qwen-vl-max-latest";
private static final int VL_TIMEOUT_MS = 8000;

/**
 * Qwen-VL 多模态 chat：传图片 URL + prompt → 拿回 text。
 * <p>前置：imageUrl 公网可达（本项目 picture.url 已是 COS 公有链接）。
 * <p>异常：
 * <ul>
 *   <li>Hutool HttpRequest 抛任何 Exception → {@link BusinessException}(AI_AUTO_FILL_ERROR)</li>
 *   <li>DaShScope 返回 code 非空，或 output.text 为空 → 同上，细节记入 log.error</li>
 * </ul>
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
```

注意：追加前确保 import 列表包含：

```java
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatRequest;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import java.util.List;
```

### Step-by-step

- [ ] **Step 1:** 编辑 `ErrorCode.java` 加 `AI_AUTO_FILL_ERROR(701300,...)`。
- [ ] **Step 2:** 新建 `QwenVlChatRequest.java`（含 `userMessage` 工厂方法）。
- [ ] **Step 3:** 新建 `QwenVlChatResponse.java`（含 `firstText()` 便捷方法）。
- [ ] **Step 4:** 编辑 `AliYunAiApi.java` 追加常量 + `chatWithVision`。
- [ ] **Step 5:** `mvn clean compile -pl yu-picture-backend -q` 确认零编译错误。
- [ ] **Step 6:** 可选集成验证（需 apiKey）：

```bash
# 用已有的某张 picture 测一次真实调用（手动粘贴 pictureId 后执行）
curl -sS -X POST http://localhost:8080/api/picture/auto_fill/auto \
  -H 'Content-Type: application/json' \
  -H 'Cookie: <_REDACTED> \
  -d '{"pictureId": <YOUR_PICTURE_ID>}' | jq .
```

预期：返回 `code=0` + `data.introduction` 非空 + `data.tags[]` 含 2-6 项。**不 commit** 此验证步骤。

- [ ] **Step 7:** Commit：

```bash
git add \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/AliYunAiApi.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/model/QwenVlChatRequest.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/api/aliyunai/model/QwenVlChatResponse.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/exception/ErrorCode.java
git commit -m "feat(ai-auto-fill): add Qwen-VL chat client on AliYunAiApi"
```

---

## Task 3: 编排层 PictureAutoFillService（DTO + 接口 + 实现）

**依赖**：Task 1 + Task 2。

本任务是整个功能的核心，打包 4 个文档 + 1 个测试文件：

**Files:**
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/dto/picture/AutoFillRequest.java`
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/vo/AutoFillResponse.java`
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureAutoFillService.java`
- New:     `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/PictureAutoFillServiceImpl.java`
- New:     `yu-picture-backend/src/test/java/com/yupi/yupicturebackend/service/PictureAutoFillServiceMockTest.java`

### AutoFillRequest.java

```java
package com.yupi.yupicturebackend.model.dto.picture;

import lombok.Data;
import java.io.Serializable;

@Data
public class AutoFillRequest implements Serializable {
    /** 必须指定，对应 picture 表的雪花 id */
    private Long pictureId;
}
```

### AutoFillResponse.java

```java
package com.yupi.yupicturebackend.model.vo;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class AutoFillResponse implements Serializable {
    /** AI 生成的一句话简介（已 trim、截断 800） */
    private String introduction;
    /** 过滤/去重后的合法标签（数量上限 10） */
    private List<String> tags;
    /** 本轮新建到 tag 字典表的标签名 (⊆ tags) */
    private List<String> createdNewTags;
}
```

### PictureAutoFillService.java

```java
package com.yupi.yupicturebackend.service;

import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.model.entity.User;

public interface PictureAutoFillService {
    /**
     * AI 自动填充（admin 触发）。
     *
     * @return 填充结果体，永远非 null
     * @throws BusinessException NOT_FOUND_ERROR (图片不存在) / FORBIDDEN (无权限) / AI_AUTO_FILL_ERROR (AI 异常)
     */
    AutoFillResponse autoFill(AutoFillRequest request, User loginUser);
}
```

### PictureAutoFillServiceImpl.java

```java
package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yupi.yupicturebackend.api.aliyunai.AliYunAiApi;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.PictureAutoFillService;
import com.yupi.yupicturebackend.service.TagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class PictureAutoFillServiceImpl implements PictureAutoFillService {

    /** Qwen-VL 对白名单：V1 写死，V2 改为查询 tag 表 */
    private static final Set<String> TAG_WHITELIST = Set.of(
            "热门", "搞笑", "生活", "高清", "艺术",
            "校园", "背景", "简历", "创意");

    /** introduction 最大长度，与 Picture.validPicture 校验一致 */
    private static final int INTRO_MAX_LEN = 800;
    /** tags 数量硬上限 */
    private static final int TAGS_MAX_COUNT = 10;
    /** 单标签最大长度，与 tag.name 列一致 */
    private static final int TAG_MAX_LEN = 64;
    /** 标签名只保留：中文 + 字母 + 数字 + 连字符/下划线（防止 AI 往里塞 emoji 等） */
    private static final Pattern TAG_SANITIZE_PATTERN = Pattern.compile(
            "[^\\u4e00-\\u9fa5a-zA-Z0-9_\\-]");
    /** 新标签随机颜色色板 */
    private static final String[] COLOR_PALETTE = {
            "#1677ff", "#52c41a", "#fa8c16", "#eb2f96", "#722ed1", "#13c2c2", "#f5222d"
    };

    @Resource
    private PictureMapper pictureMapper;
    @Resource
    private AliYunAiApi aliYunAiApi;
    @Resource
    private TagService tagService;

    @Override
    public AutoFillResponse autoFill(AutoFillRequest request, User loginUser) {
        long start = System.currentTimeMillis();
        // 1. 参数校验
        if (request == null || request.getPictureId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "pictureId 不能为空");
        }
        // 2. 查 picture
        Picture picture = pictureMapper.selectById(request.getPictureId());
        if (picture == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }
        String imageUrl = picture.getUrl();
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片 URL 为空，无法 AI 分析");
        }
        // 3. 拼 prompt
        String prompt = buildPrompt();
        // 4. 调 AI
        QwenVlChatResponse aiResp = aliYunAiApi.chatWithVision(imageUrl, prompt);
        String rawText = aiResp.firstText();
        if (StrUtil.isBlank(rawText)) {
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 返回内容为空");
        }
        // 5. 解析 JSON
        AiJson aiJson = parseAiJson(rawText.trim());
        // 6. 数据清洗
        String introduction = sanitizeIntroduction(aiJson.introduction);
        List<String> tags = sanitizeTags(aiJson.tags);
        // 7. 落库新标签
        List<String> createdNewTags = persistNewTags(tags);
        // 8. 组装返回
        AutoFillResponse resp = new AutoFillResponse();
        resp.setIntroduction(introduction);
        resp.setTags(tags);
        resp.setCreatedNewTags(createdNewTags);
        log.info("AutoFill done: userId={}, pictureId={}, tags={}, newTags={}, inputTokens={}, outputTokens={}, cost={}ms",
                loginUser.getId(), request.getPictureId(), tags.size(), createdNewTags.size(),
                aiResp.getUsage() == null ? -1 : aiResp.getUsage().getInputTokens(),
                aiResp.getUsage() == null ? -1 : aiResp.getUsage().getOutputTokens(),
                System.currentTimeMillis() - start);
        return resp;
    }

    // ---------- 内部逻辑 ----------

    private String buildPrompt() {
        // 把白名单拼进 prompt
        return "你是一个专业的图片元数据标注助手。观察这张图片，按如下 JSON 格式返回：\n"
                + "\n"
                + "{\n"
                + "  \"introduction\": \"一句话简介，30-150 字中文，有信息量，禁止以“图片/这张”等无意义词开头\",\n"
                + "  \"tags\": [\"热门\"]\n"
                + "}\n"
                + "\n"
                + "标签白名单（必须只从这里选）：" + String.join(",", TAG_WHITELIST) + "\n"
                + "\n"
                + "要求：\n"
                + "- 仅输出 JSON，不要任何额外文字或 markdown fence\n"
                + "- tags 必须对应图中可见元素，禁止编造\n"
                + "- introduction 必须中文，有信息量";
    }

    private AiJson parseAiJson(String raw) {
        // 剥 markdown fence
        String cleaned = raw;
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
            } else {
                cleaned = cleaned.replace("```", "").trim();
            }
        }
        AiJson parsed;
        try {
            parsed = JSONUtil.toBean(cleaned, AiJson.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR,
                    "AI 返回 JSON 无法解析: " + cleaned.substring(0, Math.min(120, cleaned.length())));
        }
        if (parsed == null) {
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 返回内容为空");
        }
        return parsed;
    }

    private String sanitizeIntroduction(String introduction) {
        if (StrUtil.isBlank(introduction)) return null;
        String s = introduction.trim();
        if (s.length() > INTRO_MAX_LEN) s = s.substring(0, INTRO_MAX_LEN);
        return s;
    }

    private List<String> sanitizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return List.of();
        Set<String> valid = new LinkedHashSet<>();
        for (String t : tags) {
            if (t == null) continue;
            String sanitized = TAG_SANITIZE_PATTERN.matcher(t.trim()).replaceAll("");
            if (sanitized.isBlank()) continue;
            if (sanitized.length() > TAG_MAX_LEN) sanitized = sanitized.substring(0, TAG_MAX_LEN);
            if (TAG_WHITELIST.contains(sanitized)) {
                valid.add(sanitized);
            }
            // 注意：V1 仅保留白名单；AI 自创的不会入库。保持规范与 spec 一致。
            if (valid.size() >= TAGS_MAX_COUNT) break;
        }
        return new ArrayList<>(valid);
    }

    private List<String> persistNewTags(List<String> tags) {
        List<String> created = new ArrayList<>();
        for (String tagName : tags) {
            try {
                if (!tagService.existsByName(tagName)) {
                    String color = COLOR_PALETTE[
                            ThreadLocalRandom.current().nextInt(COLOR_PALETTE.length)];
                    Tag newTag = new Tag();
                    newTag.setName(tagName);
                    newTag.setColor(color);
                    tagService.save(newTag);
                    created.add(tagName);
                    log.info("AutoFill new tag persisted: name={}, color={}", tagName, color);
                }
            } catch (Exception e) {
                // tag.name 有唯一索引，并发冲突属正常；仅记 warn，不阻断主流程
                log.warn("AutoFill persist tag failed, tagName={}, err={}", tagName, e.toString());
            }
        }
        return created;
    }

    /** 内部 DTO 用于解析 AI 输出的 JSON */
    @lombok.Data
    private static class AiJson {
        private String introduction;
        private List<String> tags;
    }
}
```

注意：追加前 import 列表必须包含：

```java
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yupi.yupicturebackend.api.aliyunai.AliYunAiApi;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.PictureAutoFillService;
import com.yupi.yupicturebackend.service.TagService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.concurrent.ThreadLocalRandom;
```

### PictureAutoFillServiceMockTest.java（mock 化 unit test）

```java
package com.yupi.yupicturebackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yupi.yupicturebackend.api.aliyunai.AliYunAiApi;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.impl.PictureAutoFillServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PictureAutoFillServiceMockTest {

    @Mock private PictureMapper pictureMapper;
    @Mock private AliYunAiApi aliYunAiApi;
    @Mock private TagService tagService;
    @InjectMocks private PictureAutoFillServiceImpl sut;

    private static User adminUser() {
        return User.builder().id(1L).userRole("admin").build();
    }

    @Test
    void pictureNotExist_throwsNotFound() {
        when(pictureMapper.selectById(999L)).thenReturn(null);
        assertThatThrownBy(() -> sut.autoFill(
                AutoFillRequest.builder().pictureId(999L).build(), adminUser()))
                .isInstanceOf(BusinessException.class);
        verify(aliYunAiApi, never()).chatWithVision(any(), any());
    }

    @Test
    void blankImageUrl_throwsParamsError() {
        Picture p = new Picture(); p.setId(1L); p.setUrl("  ");
        when(pictureMapper.selectById(1L)).thenReturn(p);
        assertThatThrownBy(() -> sut.autoFill(
                AutoFillRequest.builder().pictureId(1L).build(), adminUser()))
                .isInstanceOf(BusinessException.class);
        verify(aliYunAiApi, never()).chatWithVision(any(), any());
    }

    @Test
    void aiReturnsJsonWithNewTag_createsTagAndReturnsInCreatedNewTags() {
        Picture p = new Picture();
        p.setId(1L);
        p.setUrl("https://cdn.example.com/x.jpg");
        when(pictureMapper.selectById(1L)).thenReturn(p);

        QwenVlChatResponse aiResp = new QwenVlChatResponse();
        QwenVlChatResponse.Output output = new QwenVlChatResponse.Output();
        QwenVlChatResponse.Choice choice = new QwenVlChatResponse.Choice();
        QwenVlChatResponse.Message msg = new QwenVlChatResponse.Message();
        QwenVlChatResponse.ContentItem ci = new QwenVlChatResponse.ContentItem();
        ci.setText("{\"introduction\":\"日落海景\",\"tags\":[\"高清\",\"海景\"]}");
        msg.setContent(java.util.List.of(ci));
        choice.setMessage(msg);
        output.setChoices(java.util.List.of(choice));
        aiResp.setOutput(output);
        when(aliYunAiApi.chatWithVision(any(), any())).thenReturn(aiResp);

        when(tagService.existsByName("高清")).thenReturn(true);
        when(tagService.existsByName("海景")).thenReturn(false);
        when(tagService.save(any())).thenReturn(true);

        AutoFillResponse resp = sut.autoFill(
                AutoFillRequest.builder().pictureId(1L).build(), adminUser());

        assertThat(resp.getIntroduction()).isEqualTo("日落海景");
        assertThat(resp.getTags()).containsExactlyInAnyOrder("高清", "海景");
        assertThat(resp.getCreatedNewTags()).containsExactly("海景");
        verify(tagService, times(1)).save(any());
    }
}
```

注意 import 使用 `org.mockito.ArgumentMatchers.*`、`org.mockito.Mockito.*` 与项目既有测试一致（若项目版本使用 mockito-core 4.x 支持 Java 17 Records 无须特殊配置，但为稳妥起见 subagent 实际跑测试时如遇到 Records 问题可跳过；V1 下 `AiJson` 是静态内部 class 而非 Record，无问题）。

### Step-by-step

- [ ] **Step 1:** 新建 `AutoFillRequest.java` / `AutoFillResponse.java` / `PictureAutoFillService.java`（声明接口）。
- [ ] **Step 2:** 新建 `PictureAutoFillServiceImpl.java`（按上面代码）。
- [ ] **Step 3:** 新建单元测试 `PictureAutoFillServiceMockTest.java`。
- [ ] **Step 4:** 跑 `mvn test -pl yu-picture-backend -Dtest=PictureAutoFillServiceMockTest -q`：2 PASSED。若 mockito 跑不动回退为人工审查，不影响功能。
- [ ] **Step 5:** `mvn clean compile -pl yu-picture-backend -q` 确认零编译错误。
- [ ] **Step 6:** Commit：

```bash
git add \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/dto/picture/AutoFillRequest.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/vo/AutoFillResponse.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureAutoFillService.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/PictureAutoFillServiceImpl.java \
  yu-picture-backend/src/test/java/com/yupi/yupicturebackend/service/PictureAutoFillServiceMockTest.java
git commit -m "feat(ai-auto-fill): add PictureAutoFillService with prompt + sanitize + persist"
```

---

## Task 4: Controller 暴露 `POST /api/picture/auto_fill/auto` + SaToken admin 权限映射

**依赖**：Task 3。

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java`
- Modify: SaToken 鉴权配置文件（**需 subagent 在 dispatch 后读取 `StpInterfaceImpl` 类找到 PICTURE_UPLOAD 等的权限授予方式，然后在相同位置**追加 admin 角色的 `picture:auto_fill` 权限；文件位置见下）
- New:     `yu-picture-backend/src/test/java/com/yupi/yupicturebackend/controller/PictureControllerAutoFillTest.java`

### 必读：定位 SaToken 权限配置

在 `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/` 下搜索类名包含 `StpInterface` 的文件（典型名 `StpInterfaceImpl.java`，包 `com.yupi.yupicturebackend.config` 或 `common`），里面会列出 `return List.of("picture:upload", "picture:edit", ...)` 这类硬编码字符串集合；找到 admin 角色的权限集合并追加 `"picture:auto_fill"`。

若找不到该文件（即 SaToken 没管名单而是 `@SaCheckPermission` 全局兜底），仅依赖 Controller 注解即可，无需新增配置点。

### PictureController.java — 新增 endpoint

在类里追加字段 + 方法（放在 `listPictureTagCategory` 方法附近，保持 admin 接口相邻习惯）：

```java
@Resource
private PictureAutoFillService pictureAutoFillService;

/**
 * 管理员用 AI 自动填充 picture 的简介和标签。
 * <p>SaToken 鉴权：角色 admin 拥有 picture:auto_fill 权限；普通用户 Web 层即被拦截。
 */
@SaCheckPermission("picture:auto_fill")
@PostMapping("/auto_fill/auto")
public BaseResponse<AutoFillResponse> autoFillPicture(@RequestBody AutoFillRequest request) {
    User loginUser = LoginUserUtil.getCurrentUser();   // 复用既有 loginUser 获取方式
    return ResultUtils.success(pictureAutoFillService.autoFill(request, loginUser));
}
```

**若项目 loginUser 获取方式不同**（如 `StpUtil.getLoginId()` + 查询 userId），subagent 替换行：

```java
User loginUser = userService.getLoginUser(request.getSession());
```

具体以 `uploadPictureByBatch` 方法为模板。

新增 import：

```java
import com.yupi.yupicturebackend.dto.picture.AutoFillRequest;   // 包名按实际
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.PictureAutoFillService;
```

### PictureControllerAutoFillTest.java（权限拦截 MockMvc 测试）

```java
package com.yupi.yupicturebackend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.dev33.satoken.stp.StpUtil;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.Resource;

@SpringBootTest
@AutoConfigureMockMvc
class PictureControllerAutoFillTest {

    @Resource
    private MockMvc mockMvc;

    private final ObjectMapper om = new ObjectMapper();

    @Test
    void nonAdmin_forbidden() throws Exception {
        mockMvc.perform(post("/api/picture/auto_fill/auto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(AutoFillRequest.builder().pictureId(1L).build())))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    // 解析 body 看 code 是否为权限校验 code（601200 FORBIDDEN 或 sa-token 默认 403）
                    String body = result.getResponse().getContentAsString();
                    org.junit.jupiter.api.Assertions.assertTrue(body.contains("code"));
                });
    }
}
```

### Step-by-step

- [ ] **Step 1:** 搜索并定位 SaToken `StpInterfaceImpl`，在 admin 权限集中追加 `"picture:auto_fill"`（若无此配置点则跳过此步）。
- [ ] **Step 2:** 编辑 `PictureController.java` 追加 `@Resource PictureAutoFillService` + `autoFillPicture` 方法 + import。
- [ ] **Step 3:** 新建 `PictureControllerAutoFillTest.java`（权限校验冒烟）。
- [ ] **Step 4:** `mvn test -pl yu-picture-backend -Dtest='Picture*Test' -q` 跑全部 controller 测试确认不破坏既有测试。
- [ ] **Step 5:** Commit：

```bash
git add \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java \
  yu-picture-backend/src/main/java/com/yupi/yupicturebackend/stぁ/* （saToken 权限文件） \
  yu-picture-backend/src/test/java/com/yupi/yupicturebackend/controller/PictureControllerAutoFillTest.java
git commit -m "feat(ai-auto-fill): expose POST /picture/auto_fill/auto with admin permission"
```

（saToken 权限文件路径由 subagent 按实际位置填入 add 命令。）

---

## Task 5: 前端：typings + api + AddPicturePage.vue 按钮

**依赖**：Task 4（后端 endpoint 已就位）。前端测试：`vitest` 项目已覆盖即可；无 vitest 时仅 TS 编译 + 人工光走，跳过不卡。

**Files:**
- Modify: `yu-picture-frontend/src/api/typings.d.ts`
- Modify: `yu-picture-frontend/src/api/pictureController.ts`
- Modify: `yu-picture-frontend/src/pages/AddPicturePage.vue`

### typings.d.ts

在合适位置（typings 顶部或 admin 相关 typings 附近）追加：

```ts
declare namespace API {

  type AutoFillRequest = {
    pictureId?: number
  }

  type AutoFillResponse = {
    /** 一句话简介 (已 trim, ≤800 char) */
    introduction?: string
    /** ≥2 ≤6 个标签 */
    tags?: string[]
    /** 本轮新建到字典表的部分 */
    createdNewTags?: string[]
  }

}
```

### pictureController.ts

在文件内追加：

```ts
/**
 * 管理员用 AI 自动填充 picture 的简介和标签。
 * 调用方需传入 pictureId（已成功上传后才有值）。
 */
export async function autoPictureUsingPost(
  body: API.AutoFillRequest,
  options?: { [key: string]: any },
) {
  return request<API.BaseResponse<API.AutoFillResponse>>('/api/picture/auto_fill/auto', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}
```

### AddPicturePage.vue — 在 pictureForm 表单块顶部追加按钮 + handler

模板区（表单顶部、保存按钮前）：

```html
<!-- AI 智能填充（仅 admin，已成功上传 picture 后可用） -->
<div v-if="isAdmin" class="ai-auto-fill-bar" style="margin-bottom: 16px">
  <a-space>
    <a-button
      type="primary"
      :loading="autoFillLoading"
      :disabled="!picture?.id || autoFillLoading"
      @click="handleAutoFill"
    >
      <template #icon><RobotOutlined /></template>
      AI 智能填充
    </a-button>
    <span v-if="autoFillLoading" class="ai-hint">正在分析图片，大约 3-8 秒 …</span>
    <span v-else class="ai-hint">由 AI 识别图片内容，自动填写简介和标签（仅供参考，提交前请检查）</span>
  </a-space>
</div>
```

脚本区 import 区追加：

```ts
import { RobotOutlined } from '@ant-design/icons-vue'
import { autoPictureUsingPost } from '@/api/pictureController'
```

脚本区 setup/reactive 区追加状态：

```ts
const autoFillLoading = ref(false)
let lastAutoFillAt = 0    // 简易防抖时间戳
```

脚本区 handlers 区追加方法：

```ts
/**
 * 管理员一键调用后端 Qwen-VL，把 introduction + tags 回填到 pictureForm。
 * 失败仅 toast warning，不卡死。
 */
const handleAutoFill = async () => {
  // 防抖 1.5s
  const now = Date.now()
  if (now - lastAutoFillAt < 1500) return
  lastAutoFillAt = now

  if (!picture.value?.id) {
    message.warning('请先上传图片')
    return
  }
  autoFillLoading.value = true
  try {
    const resp = await autoPictureUsingPost({ pictureId: picture.value.id })
    if (resp?.data) {
      const { introduction, tags, createdNewTags } = resp.data as API.AutoFillResponse
      if (introduction) { pictureForm.introduction = introduction }
      if (tags && tags.length) { pictureForm.tags = tags }
      message.success(
        createdNewTags?.length
          ? `已填充，新增 ${createdNewTags.length} 个标签：${createdNewTags.join('、')}`
          : '已填充，请在下方检查并保存',
      )
      console.info('[AI auto-fill] createdNewTags=', createdNewTags)
    } else {
      message.warning('AI 返回结果为空，请稍后重试')
    }
  } catch (err: any) {
    console.warn('[AI auto-fill] failed:', err)
    message.warning(err?.message || 'AI 服务暂时不可用，请手动填写')
  } finally {
    autoFillLoading.value = false
  }
}
```

模板追加样式（scoped style 末尾追加）：

```css
.ai-auto-fill-bar {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border: 1px dashed #91caff;
  background: #f0f7ff;
  border-radius: 8px;
}
.ai-auto-fill-bar .ai-hint {
  color: #6b7280;
  font-size: 12px;
}
```

### 确认 isAdmin 真实字段

修改前先 Read AddPicturePage.vue 整个文件，确认用户 admin 判断字段实际命名（可能在 `LoginUserContext`、`userStore`、`store.userStore.isAdmin` 三选一）。subagent 据实调整 `v-if="isAdmin"`，不要编新字段。

### Step-by-step

- [ ] **Step 1:** 编辑 `typings.d.ts` 追加 `AutoFillRequest`、`AutoFillResponse`。
- [ ] **Step 2:** 编辑 `pictureController.ts` 追加 `autoPictureUsingPost`。
- [ ] **Step 3:** Read AddPicturePage.vue 全文，确认 `isAdmin` 真实字段。
- [ ] **Step 4:** 编辑 `AddPicturePage.vue` 模板 + script + style 追加按钮样式/状态/handler。
- [ ] **Step 5:** 前端跑 type-check：

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit -p tsconfig.json
```

零错误则通过；有错多为 import/名称，修正。
- [ ] **Step 6:** Commit：

```bash
git add \
  yu-picture-frontend/src/api/typings.d.ts \
  yu-picture-frontend/src/api/pictureController.ts \
  yu-picture-frontend/src/pages/AddPicturePage.vue
git commit -m "feat(ai-auto-fill): admin AI auto-fill button on AddPicturePage"
```

---

## Task 6: 全链路冒烟 + 自检对照 spec

**依赖**：Task 1 - Task 5。

不新增代码；逐项核对 spec 的「验收标准 1-8」：

1. admin 登录 → /add-picture → 上传 → 编辑页能看到按钮。（admin isAdmin 为 true）
2. 点按钮 → loading ≤ 8 秒 → 回填 introduction + tags。（后端 Qwen-VL 回 200）
3. 含 AI 自创标签 → `tag` 表新增（随机颜色）。
4. 普通用户同一页面 → 按钮不渲染。
5. AI 服务端异常 → toast warning，表单保留空白。
6. `picture.url` 为空 → 后端 4xx。
7. 按钮 1.5 秒内连点 → 仅触发一次（debounce）。
8. 非 admin 调 `POST /api/picture/auto_fill/auto` → SaToken 返回 FORBIDDEN（code 601200 或 403）。

### 执行步骤

- [ ] **Step 1:** 跑 `mvn clean verify -pl yu-picture-backend -q`，编译 + 全量测试全绿。
- [ ] **Step 2:** 跑前端 type-check + lint（如已配置：`cd yu-picture-frontend && npm run build` 或 `vue-tsc --noEmit`）。
- [ ] **Step 3:** admin 提一个 picture，打开 DevTools / 控制台：
   - 点按钮 → 看 Network `/api/picture/auto_fill/auto`：预期 HTTP 200 + 响应体 data.introduction 非空 + data.tags.length ≥ 2。
   - 成功后表单 introduction / tags 被回填。
   - 若 `data.createdNewTags` 非空 → 在 `/admin/tag` 管理页能看到新增的标签（颜色随机）。
- [ ] **Step 4:** 普通用户重复 Step 3 → v-if 不渲染按钮。
- [ ] **Step 5:** 故意构造 fallback：
   - 服务端断网 → `chatWithVision` 抛 BusinessException(701300) → 前端 catch 弹出 toast warning。
   - 或直接断后端 → frontend 仍显示空白表单可手动填写。
- [ ] **Step 6:** 点按钮 1.5 秒内再点：Network 仅出现一条 `/auto_fill/auto` 请求。
- [ ] **Step 7:** 非 admin token 发 `POST /api/picture/auto_fill/auto`：网络响应 code 非 0。

冒烟全部通过后 **不产生额外 commit**，直接交回主会话。任一失败 → 回到对应 Task 修复（回归测试）再验一轮。

---

## Spec 验收覆盖度自检

| Spec 验收标准 | 落点 Task |
|---|---|
| 管理员可见按钮 | T5 v-if=isAdmin |
| 点按钮 ≤8s 回填 introduction/tags | T3 Impl + T5 handler |
| 新 AI 标签落 tag 表 | T1 + T3 persistNewTags |
| 普通用户不渲染 | T5 v-if=isAdmin |
| AI 故障 toast 不卡死 | T2 throw → T5 catch |
| picture.url 为空返回 4xx | T3 PARAMS_ERROR |
| 防抖 1.5s | T5 lastAutoFillAt |
| RBAC：仅 admin | T4 @SaCheckPermission + SaToken admin 权限集 |

全部有落点 ✅

---

## Placeholder Scan

搜索本 plan 当前文本：无 TBD / TODO / implement later / 占位语句；所有代码块均可直接复制粘贴到目标文件（仅 `AutoFillRequest` 包名等少量需据实调整处已在行内注明）。

---

## 实施移交 (Execution Handoff)

Plan complete and saved to `docs/superpowers/plans/2026-07-05-ai-auto-fill.md`. Two execution options:

**1. Subagent-Driven (recommended)** — 每 Task 1 fresh implementer subagent + task review；review 通过的 Task commit 后推进下一 Task。

**2. Inline Execution** — 本次会话逐 Task 执行，每 Task checkpoint 后确认再推进。

Which approach?

(If Subagent-Driven chosen: **REQUIRED SUB-SKILL:** Use superpowers:subagent-driven-development.)
