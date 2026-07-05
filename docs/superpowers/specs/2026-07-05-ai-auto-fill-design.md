# AI 智能填充（编辑页手动触发）设计文档

> **For agentic workers:** 本文件是需求规格的权威来源。实现计划见 `docs/superpowers/plans/2026-07-05-ai-auto-fill.md`；执行用 superpowers:subagent-driven-development。

**Goal:** 图片上传成功后，管理员在编辑页按「AI 智能填充」按钮，后端调用 DashScope Qwen-VL 模型看图并生成 `{ introduction, tags[] }`，AI 创造的新标签落进 `tag` 字典表，现有标签按白名单过滤，结果回显到表单供管理员审核后保存。

**Architecture:** Qwen-VL 复用现有 `AliYunAiApi` 的 Hutool Http 模板和 `aliYunAi.apiKey`，新增编排层 `PictureAutoFillService` 聚合调用（picture 查找 → AI 调用 → 标签落库 → 回显）。Controller 暴露 `POST /api/picture/auto_fill/auto`，管理员权限由 SaToken 兜底；前端仅在 isAdmin 时渲染按钮，loading + 防抖，AI 故障时 toast 降级、不卡死表单。

**Tech Stack:** Spring Boot 3.5 + Hutool `HttpRequest`（复用 AliYunAiApi 同样的 HTTP 客户端模式） + MyBatis + DashScope `qwen-vl-max-latest` + Vue 3 + ant-design-vue + axios（前端已有）。

## 决策记录

| 决策点 | 选择 | 放弃 | 原因 |
|---|---|---|---|
| 触发时机 | 编辑页手动按钮 | 上传时同步 / 异步后台 + 轮询 | 上传性能无损 / 用户全控 / AI 故障不污染上传 |
| 模型 | DashScope `qwen-vl-max-latest`，复用现有 `aliYunAi.apiKey` | 新引入 OpenAI / DeepSeek | 同一把 key、同一账户、零新依赖 |
| 使用权限 | 仅管理员（`isAdmin` 前端 v-if + 后端 `@SaCheckPermission` 双保险） | 全员可用 / 按空间开关 | 成本可被管理员自己约束，避免用户滥用 |
| 新增的 AI 标签 | 自动 INSERT IGNORE 进 `tag` 表（随机颜色） | 静默丢弃 | 管理员在环 → AI 新标签落表是正向增长，管理员可审核/清理 |
| 现有标签过滤 | 前端+后端双端皆用白名单（热门,搞笑,生活,高清,艺术,校园,背景,简历,创意）硬编码 | 每次请求前读 tag 表 | V1 写死控制 prompt 大小 & 解耦 SQL+AI；V2 可改 |
| 新增数据库列 | 无（不改表结构） | 加 has_auto_fill 字段 | 通过读 picture.tags / introduction 是否为空判断，避免 schema 迁移 |
| 图片输入方式 | 复用 `picture.url` 公网 URL，传 `image` content 给 Qwen-VL | 后端下载图片再 base64 | Qwen-VL 支持 image_url 模式，省带宽省耗时 |

## 数据流程

```
管理员登录
  │
  └─ 进入 /add-picture 页面 + 上传 → 后端落库 (picture)
                                   │ picture.url 有效
  ▼
管理员点击「AI 智能填充」按钮
  │ 前端: loading v-if=isAdmin, 防抖 1.5s
  ▼
POST /api/picture/auto_fill/auto
  │ req: { pictureId: Long }
  ▼
PictureAutoFillController                   ← @SaCheckPermission("picture:auto_fill")
  │
  ▼
PictureAutoFillServiceImpl.autoFill(req, loginUser)
  │
  ├─ 1. 校验 admin 权限（SaToken 兜底）
  ├─ 2. pictureMapper.selectById(pictureId) → 不存在则 NOT_FOUND_ERROR
  ├─ 3. 取 picture.url（公网可达）
  ├─ 4. 拼 system prompt（见 §Prompt）
  ├─ 5. aliYunAiApi.chatWithVision(url, prompt)
  │      → POST dashscope.aliyuncs.com/api/v1/services/aigc/vlml-generation
  │      → Authorization: Bearer ${aliYunAi.apiKey}
  │      → 超时 8s，异常 catch + log.error，返回 500 + 文案降级
  ├─ 6. 解析 AI 输出：剥 ```json fence，反序列化 AIJson { introduction, tags[] }
  │      └─ 解析失败 → throw ErrorCode.SYSTEM_ERROR + "AI 返回格式异常, 请手动填写"
  ├─ 7. 数据清洗:
  │      ├─ introduction.trim() → 最长 800 char
  │      ├─ tags dedupe → 数量限 10
  │      ├─ 正则清洗标签名: 仅保留中文/字母/数字，64 char 上限，否则丢弃
  │      └─ 任一标签包含乱码（Unicode 非法字符），整标签丢弃
  ├─ 8. 落库新标签:
  │      ├─ for tag in tags:
  │      │    if (!tagService.existsByName(tag)):
  │      │        tagService.internalCreate(tag, 随机颜色)   // INSERT IGNORE 语义
  │      │        createdNewTags.add(tag)
  ├─ 9. 返回 AutoFillResponse { introduction, tags, createdNewTags }
  ▼
前端收到 → 回填 pictureForm: introduction / tags
         → message.success("已填充" + (createdNewTags.isEmpty ? "" : "，新增标签 " + createdNewTags.size + " 个"))
         → loading 归位；管理员手调 → 提交
  ▼
管理员点「保存」 → 调 editPictureUsingPost() 落到 picture 行 → 路由到 /picture/{id}
```

## Prompt 设计（核心）

```
你是一个专业的图片元数据标注助手。观察这张图片，按如下 JSON 格式返回:

{
  "introduction": "一句话简介, 30-150字中文, 有信息量, 禁止以'图片'、'这张'等无意义词开头",
  "tags": ["热门"]                       // 2-6 个中文标签, 必须从白名单选
}

标签白名单(必须只从这里选): 热门,搞笑,生活,高清,艺术,校园,背景,简历,创意

要求:
- 仅输出 JSON, 不要任何额外文字或 markdown fence
- tags 必须对应图中可见元素, 禁止编造
- introduction 必须中文、有信息量
```

> V2 演进：把标签白名单改为 pictureAutoFillService 在构造 prompt 前 `tagService.listAllTags().stream().map(TagVO::getName)` 动态查询，从而实现 AI 自创的新标签也能在下一个请求里被 Qwen-VL 选到。

## 新增 / 修改文件（最终交付清单）

```
[新] yu-picture-backend/.../api/aliyunai/AliYunAiApi.java       (+ chatWithVision 方法 + QwenVlChatRequest 内部类)
[新] yu-picture-backend/.../api/aliyunai/model/QwenVlChatResponse.java
[新] yu-picture-backend/.../api/aliyunai/model/QwenVlChatRequest.java
[新] yu-picture-backend/.../dto/picture/AutoFillRequest.java
[新] yu-picture-backend/.../vo/AutoFillResponse.java
[新] yu-picture-backend/.../service/PictureAutoFillService.java
[新] yu-picture-backend/.../service/impl/PictureAutoFillServiceImpl.java
[改] yu-picture-backend/.../service/TagService.java             (+ existsByName, internalCreate 声明)
[改] yu-picture-backend/.../service/impl/TagServiceImpl.java    (+ 实现)
[改] yu-picture-backend/.../controller/PictureController.java   (+ @SaCheckPermission POST /auto_fill/auto)
[改] yu-picture-backend/.../exception/ErrorCode.java            (+ AI_AUTO_FILL_ERROR code 701300)
[改] yu-picture-frontend/src/api/pictureController.ts           (+ autoPictureUsingPost)
[改] yu-picture-frontend/src/api/typings.d.ts                  (+ AutoFillResponse)
[改] yu-picture-frontend/src/pages/AddPicturePage.vue          (+ 按钮 + 调用逻辑 + isAdmin 引用)
```

## 鉴权

- 沿用 SaToken（与项目其他接口一致的鉴权框架，不引入新鉴权依赖）
- Controller 上: `@SaCheckPermission("picture:auto_fill")` 并在 SaToken 初始化时为 admin 角色授予该权限（参考已有 `PICTURE_UPLOAD` 等权限的配置方式）
- 前端: `isAdmin` 通过已有的 `LoginUserContext` 或 `store.userStore.isAdmin` 取得（需确认现有字段 — 如 unknown 就由实现层在 coding 时确认并填入 dispatch prompt）

## 容错 / 降级矩阵

| 失败点 | 后端 | 前端 |
|---|---|---|
| picture 不存在 / 无权限 | 4xx `BaseResponse.error` | message.error / 表单保留空白 |
| AI 调用超过 8s | log.error + 返回 `AI_AUTO_FILL_ERROR(701300, "AI 服务暂时不可用, 请手动填写")` | message.warning，表单保留空白 |
| AI 返回非 JSON | 同上 | 同上 |
| AI 返回字段超长 | introduction 截断 800 / trim / tags 去重限 10 | 显示截断后的值 |
| AI 自创标签包含乱码 | 正则清洗 + 丢弃该标签 | — |
| AI 落库冲突（tag.name 唯一） | INSERT IGNORE（或 try/catch 忽略） | — |

## 成本 / 安全

- **按钮防抖 1.5s**
- **后端日志**: admin userId + pictureId + 调用耗时 ms + 返回 token usage (从 `response.usage` 取)
- **Qwen-VL endpoint 超时 8s** (避免长时间 hang)
- **随机颜色**: 色板 `["#1677ff","#52c41a","#fa8c16","#eb2f96","#722ed1","#13c2c2"]` 随机选

## 后续演进 (V2 / V3)

- [V2] prompt 白名单改为每次调前从数据库读（让 AI 自创的后续标签可被选中）
- [V2] admin 维度每日限额（Redis 计数）
- [V3] AI 自动填充简介 → 同时写入 review 草稿（配合审核流）
- [V3] 批量触发现有图片（分页扫旧 AI未填充图片）

## 验收标准

1. 管理员登录，进入 /add-picture，上传一张图片，在渲染出的编辑表单顶部看到「AI 智能填充」按钮
2. 点按钮 → 显示 loading；8 秒内返回值（模拟 ≤ 3s），introduction 回填进简介 textarea、tags 回填进 tag 选择器
3. 标签中若含 AI 自创的 → `tag` 表同步新增一条（颜色随机）
4. 普通用户（非 admin）进入同一页面 → 按钮不渲染
5. AI 接口挂掉 → 前端 toast warning，表单保留空白、管理员可手动填
6. picture.url 为空（异常未上传）→ 后端 4xx 报错
7. 按钮快速连点 → 仅触发一次（防抖 1.5s）
8. 完整 RBAC: 用 SaToken admin 才能调，前端 v-if 仅控制按钮显示
