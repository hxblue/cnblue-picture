## Task 10: 端到端手动验收

**Files:**
- 无新文件（手工操作）

- [ ] **Step 1: 初始化数据库**

连接 `yu_picture` 数据库，执行 `sql/tag_category_init.sql`：

```bash
mysql -u root -p yu_picture < sql/tag_category_init.sql
```

期望：两张表创建成功，默认数据插入成功，主键从 1 开始。

- [ ] **Step 2: 启动后端**

```bash
cd yu-picture-backend && ./mvnw spring-boot:run
```

期望：日志中出现 `Started YuPictureApplication` 类名（与当前启动类一致）

- [ ] **Step 3: 启动前端**

```bash
cd yu-picture-frontend && npm run dev
```

期望：Vite 启动在 `http://localhost:5173` 之类端口

- [ ] **Step 4: 登录管理员账号，访问 `/admin/tagManage`**

检查项（全部应通过）：
- [ ] 默认 9 条标签完整显示，分页、颜色为空时回退到默认 Ant Design 样式
- [ ] "新增" 弹窗正常、新增后刷新列表
- [ ] "编辑" 改名流程正常、"名称已存在" 消息呈现
- [ ] 新建标签并在图片详情中引用它后，尝试删除该标签应看到"已被 N 张图片使用，无法删除"消息，删除失败
- [ ] 未引用的标签可删除成功

- [ ] **Step 5: 访问 `/admin/categoryManage`**

同上检查（默认 5 条、增删改、删除保护）。

- [ ] **Step 6: 验证改造后的 tag_category 接口**

```bash
curl -s http://localhost:8123/api/picture/tag_category | jq .
```

期望：返回的 tagList / categoryList 与数据库数据一致。

- [ ] **Step 7: 验证鉴权**

未登录或非管理员访问 `/api/tag/add` 应返回 HTTP 401/403（旧版 AOP 通过 NotPermissionException → GlobalExceptionHandler 转为 NO_AUTH_ERROR）。

---

## API 快速索引（Task 5 完成后参考）

| 端点 | 方法 | 鉴权 | 作用 |
|---|---|---|---|
| `/api/tag/add` | POST | admin | 新增标签 |
| `/api/tag/edit` | POST | admin | 编辑标签 |
| `/api/tag/delete` | POST | admin | 删除标签 |
| `/api/tag/list/page` | POST | admin | 分页搜索 |
| `/api/tag/list/all` | GET | 登录 | 全量列表 |
| `/api/category/add` | POST | admin | 同上 |
| `/api/category/edit` | POST | admin | 同上 |
| `/api/category/delete` | POST | admin | 同上 |
| `/api/category/list/page` | POST | admin | 同上 |
| `/api/category/list/all` | GET | 登录 | 同上 |
| `/api/picture/tag_category` | GET | 公开 | 改造后从 DB 读取 |

## 自检（Spec coverage）

| Spec 章节 | 对应 Task |
|---|---|
| §2 数据库设计 | Task 1 (SQL) |
| §3.1 Entity / Mapper | Task 2 |
| §3.6 DTO + §3.7 VO | Task 3 |
| §3.3 Service / §3.5 删除保护 | Task 4 |
| §3.2 Controller / §3.8 改造 tag_category | Task 5 |
| §4.5 前端 API 客户端 | Task 6 |
| §4.1 TagManagePage | Task 7 |
| §4.1 CategoryManagePage | Task 8 |
| §4.2 路由 | Task 9 |
| §7 验收清单 | Task 10 |

无遗漏。Task 4 引入 `TagServiceImpl` 内部注入 `PictureMapper` 代替注入 `PictureService`，是为了避免 `Service` 层在 Tag 与 Picture 之间形成双向依赖——这符合 spec §3.5 的设计，同时保持代码可行性；spec 未明确要求注入方向，这种调整是合理实现细节。

## 执行交接

计划已保存到 `docs/superpowers/plans/2026-07-05-tag-category-management.md`。两条路径：

1. **Subagent 驱动（推荐）** — 每 Task 派发一个子代理，Task 间 review；适合想完全放手让法典自动跑
2. **内联执行** — 在主会话中用 `executing-plans` 按批次推进，关键 Task 后人工确认

你倾向哪种？
