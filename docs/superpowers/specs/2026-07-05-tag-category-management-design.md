# 标签与分类动态管理 — 设计文档

- **日期**: 2026-07-05
- **后端范围**: 仅旧版 `yu-picture-backend`（`yu-picture-backend-ddd` 暂不涉及）
- **前端范围**: `yu-picture-frontend`（Vue 3 + TS + Ant Design Vue 4）
- **状态**: 待实现

---

## 1. 背景与目标

当前 `/api/picture/tag_category` 接口把标签列表（"热门/搞笑/生活..."）和分类列表（"模板/电商/表情包..."）硬编码在 Controller 里。本次需求引入独立的数据库表，通过后台管理界面动态维护标签与分类，具备增删改查、分页搜索、唯一名校验、删除保护（被引用的标签/分类不可删除）、可选颜色字段（前端彩色徽章展示）。

保留图片表 `picture` 的 `category` varchar 与 `tags` JSON 字段不变（向后兼容），新建的两张表仅作为"候选池"与引用校验用。

---

## 2. 数据库设计

### 2.1 表 `tag`

```sql
CREATE TABLE `tag` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(64)  NOT NULL                COMMENT '标签名',
  `color`       VARCHAR(16)  DEFAULT '#1677ff'       COMMENT '展示颜色（十六进制），为空时前端使用默认样式',
  `createTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `isDelete`    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`name`)
) COMMENT = '标签表';
```

### 2.2 表 `category`

```sql
CREATE TABLE `category` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(64)  NOT NULL                COMMENT '分类名',
  `color`       VARCHAR(16)  DEFAULT '#1677ff'       COMMENT '展示颜色（十六进制），为空时前端使用默认样式',
  `createTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `isDelete`    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) COMMENT = '分类表';
```

### 2.3 初始化数据（沿用现有硬编码）

```sql
INSERT INTO `tag`(`name`) VALUES
('热门'),('搞笑'),('生活'),('高清'),('艺术'),('校园'),('背景'),('简历'),('创意');

INSERT INTO `category`(`name`) VALUES
('模板'),('电商'),('表情包'),('素材'),('海报');
```

### 2.4 图片表 `picture`

不做结构变更。保留 `category` varchar + `tags` JSON 字符串字段。

---

## 3. 后端设计（yu-picture-backend）

### 3.1 分层与文件清单

| 分层 | Tag 模块 | Category 模块 |
|---|---|---|
| Entity | `model.entity.Tag` | `model.entity.Category` |
| DTO | `model.dto.tag.TagAddRequest` `TagEditRequest` `TagQueryRequest` | `model.dto.category.*` 同上结构 |
| VO | `model.vo.TagVO` | `model.vo.CategoryVO` |
| Mapper | `mapper.TagMapper extends BaseMapper<Tag>` | `mapper.CategoryMapper extends BaseMapper<Category>` |
| Service | `service.TagService` + `impl.TagServiceImpl` | `service.CategoryService` + `impl.CategoryServiceImpl` |
| Controller | `controller.TagController` | `controller.CategoryController` |

### 3.2 接口清单（Category 结构一致，仅路径前缀 /tag/ ↔ /category/）

| 方法 | 路径 | 鉴权 | 作用 | 备注 |
|---|---|---|---|---|
| POST | `/tag/add` | `@AuthCheck(mustRole = admin)` | 新增标签 | 校验 name 长度 1-32，唯一 |
| POST | `/tag/edit` | `@AuthCheck(mustRole = admin)` | 编辑标签 | id 存在、改名不冲突 |
| DELETE | `/tag/delete` | `@AuthCheck(mustRole = admin)` | 删除标签 | 扫描 picture.tags，占用则拒绝 |
| POST | `/tag/list/page` | `@AuthCheck(mustRole = admin)` | 分页模糊搜索 | 用于管理界表格 |
| GET | `/tag/list/all` | 登录用户 | 全量列出（不分页） | 给编辑图片页下拉候选 |
| GET | `/picture/tag_category` | 公开 | **改造**为从 DB 读取 | 已有接口，查两张表返回 PictureTagCategory |

### 3.3 Service 关键方法（Tag 为例）

```java
boolean addTag(TagAddRequest req);
boolean editTag(TagEditRequest req);
boolean deleteTag(Long id);
Page<TagVO> listTagByPage(TagQueryRequest req);
List<TagVO> listAllTags();
boolean isTagUsed(String tagName);
```

### 3.4 校验规则与异常

- **addTag**：name 长度 1-32，`isTagUsed` ≡ false；冲突抛 `BusinessException(ErrorCode.PARAMS_ERROR, "名称已存在")`
- **editTag**：id 非空、存在，改名后与其它记录名称不冲突
- **deleteTag**：id 存在；调用 `isTagUsed(name)` 命中则抛 `BusinessException(ErrorCode.OPERATION_ERROR, "该标签已被 X 张图片使用，无法删除")`；否则逻辑删除

### 3.5 删除保护实现（关键细节）

`picture.tags` 字段存储为 JSON 数组字符串，如 `["热门","搞笑"]`。

为精确匹配避免 LIKE 的子串误匹配，`isTagUsed` 使用如下查询：

```java
// TagServiceImpl
public boolean isTagUsed(String tagName) {
    String quoted = "\"" + tagName + "\"";
    QueryWrapper<Picture> qw = new QueryWrapper<>();
    qw.like("tags", quoted);
    return pictureService.exists(qw);
}
```

- `quoted` 形如 `"热门"`，LIKE 模式为 `%\"热门\"%`
- 精确命中 JSON 数组元素，避免"热门"误匹配到"XX热门XX"
- 必要时获取引用数用于提示，可改成 `pictureService.count(qw)` 拼消息

### 3.6 DTO 字段

**TagAddRequest / CategoryAddRequest:**
- `name: String` (必填 1-32)
- `color: String` (可选，默认 #1677ff)

**TagEditRequest / CategoryEditRequest:**
- `id: Long` (必填)
- `name: String` (必填)
- `color: String` (可选)

**TagQueryRequest / CategoryQueryRequest:**
- 继承现有 `PageRequest`
- `name: String` (可选，模糊搜索)

### 3.7 鉴权

沿用旧版已有的 `@AuthCheck` AOP（`AuthInterceptor.java`），通过 `UserConstant.ADMIN_ROLE` 校验管理员角色。

### 3.8 改造既有接口

`PictureController.listPictureTagCategory()` 改造为：

```java
@GetMapping("/tag_category")
public BaseResponse<PictureTagCategory> listPictureTagCategory() {
    PictureTagCategory vo = new PictureTagCategory();
    vo.setTagList(tagService.listAllTags().stream().map(TagVO::getName).toList());
    vo.setCategoryList(categoryService.listAllCategories().stream().map(CategoryVO::getName).toList());
    return ResultUtils.success(vo);
}
```

---

## 4. 前端设计（yu-picture-frontend）

### 4.1 新增文件

```
src/
├── api/tagController.ts          // addTag/editTag/deleteTag/listTagByPage/listAllTags
├── api/categoryController.ts     // 同上
├── pages/admin/TagManagePage.vue
└── pages/admin/CategoryManagePage.vue
```

### 4.2 路由

在 `src/router/index.ts` 新增两条（与 `UserManagePage` / `PictureManagePage` 同级）：

```ts
{ path: '/admin/tagManage', name: '标签管理', component: TagManagePage },
{ path: '/admin/categoryManage', name: '分类管理', component: CategoryManagePage },
```

### 4.3 TagManagePage / CategoryManagePage 结构

沿用 `UserManagePage.vue`（旧版）的模板风格：

- **顶部**：`a-form layout="inline"` 搜索框（label="名称"，allow-clear），按钮 "搜索"
- **底部**：`a-table` 带分页 `pagination` + `@change`
- **右上角**："新增"按钮 → 触发 `a-modal` 弹窗（含 name + color 字段，color 使用 `<a-input>` + 简单校验；可选）
- **操作列**：`编辑`（弹同 modal） + `a-popconfirm` 二次确认后 `删除`

**TagManagePage 关键列定义：**

```ts
const columns = [
  { title: 'ID', dataIndex: 'id', width: 80 },
  {
    title: '名称', dataIndex: 'name',
    customRender: ({ record }) =>
      h(Tag, { color: record.color || undefined }, () => record.name)
  },
  { title: '创建时间', dataIndex: 'createTime',
    customRender: ({ text }) => dayjs(text).format('YYYY-MM-DD HH:mm:ss') },
  { title: '操作', key: 'action', width: 160 },
]
```

颜色为空时 `color` 传 `undefined`，Ant Design Vue 的 `<a-tag>` 回退到默认样式。

### 4.4 删除失败处理

```ts
const doDelete = async (id: number) => {
  try {
    const res = await deleteTagUsingPost({ id })
    if (res.data.code === 0) {
      message.success('删除成功')
      fetchData()
    }
  } catch (err: any) {
    message.error(err?.response?.data?.message || '删除失败，请稍后重试')
  }
}
```

业务错误码通过 `BaseResponse.message` 透出（如"该标签已被 N 张图片使用，无法删除"）。

### 4.5 编辑图片页适配

`AddPicturePage.vue` 与 `PictureDetailPage`（等用到标签/分类候选的组件）：

- 原来调用 `listPictureTagCategoryUsingGet()` 拿 `{ tagList, categoryList }`——保持兼容，无需改前端此处
- 下拉选项粘贴/自由输入仍然允许（候选池 + 自由文本二选一）

---

## 5. 错误码

不新增 ErrorCode 枚举值，复用：

| 场景 | ErrorCode | message 示例 |
|---|---|---|
| 名称重复 | PARAMS_ERROR (40000) | "名称已存在" |
| 名称空 / 超长 | PARAMS_ERROR | "名称长度需在 1-32 个字符" |
| 占用中 | OPERATION_ERROR (50001) | "该标签已被 3 张图片使用，无法删除" |
| 数据不存在 | NOT_FOUND_ERROR (40400) | "标签不存在" |

---

## 6. 实现顺序

1. 建表 SQL + 初始化数据 SQL（文件放置在根目录 `sql/tag_category_init.sql`，由 DBA 或开发自行执行）
2. Entity（Tag / Category）
3. Mapper（TagMapper / CategoryMapper）
4. DTO / VO
5. Service 接口 + 实现
6. Controller
7. 改造 `PictureController.tag_category`
8. 前端 `api/tagController.ts` + `api/categoryController.ts`
9. 前端 `TagManagePage.vue` + `CategoryManagePage.vue`
10. 路由注册

---

## 7. 验收清单

- [ ] 管理员可登录后访问 `/admin/tagManage`、`/admin/categoryManage`
- [ ] 新增、编辑、分页搜索、（软）删除功能正常
- [ ] 重复名提示"名称已存在"
- [ ] 已被图片引用的标签/分类删除时拒绝并告知引用数
- [ ] 空颜色时前端显示默认样式
- [ ] `/api/picture/tag_category` 返回数据来自数据库（首次打开页面能看到初始化数据）
- [ ] 普通用户不可访问（未登录 / 非 admin 均 401 / 403）

---

## 8. 边界与未纳入

- 图片表不做结构迁移（已存在的冗余字段保留，不在本项目做 JSON → 关联表的重构）
- 不做标签/分类的层级嵌套（如子分类）
- 不做批量导入 / 导出
- `yu-picture-backend-ddd` 不实现（有意推迟到下次迭代）
