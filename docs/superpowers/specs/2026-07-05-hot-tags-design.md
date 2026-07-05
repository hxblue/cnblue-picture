# 热门标签 / 热门分类 设计说明

> **日期**: 2026-07-05
> **涉及项目**: yu-picture（前端 yu-picture-frontend + 旧后端 yu-picture-backend）
> **决策方式**: brainstorming 三个关键决策均由用户拍板

---

## 一、需求背景

鱼皮图片系统目前已具备动态标签 / 分类管理能力，标签与分类记录在独立的 `tag` / `category` 表中，`picture` 表以 JSON 数组（`tags`）和普通字符串（`category`）反范式引用它们。但首页目前只展示全量标签 / 分类，用户必须一个个点过去才知道哪些内容更多。

**目标**：在首页显著位置展示「热门标签」「热门分类」，帮助用户更快找到感兴趣的内容；并在后台标签 / 分类管理表格里把「使用次数」暴露给管理员，配合管理决策（清理 0 使用次数的冗余标签等）。

---

## 二、三个关键设计决策

| 主题 | 选择 | 说明 |
|---|---|---|
| ① 怎样统计「使用次数」 | **定时任务 + 冗余计数字段** | 在 `tag` / `category` 表新增 `use_count` BIGINT 列，定时任务每 5 分钟从 `picture` 表 COUNT 一遍写入。热榜接口读这个字段。最终一致、图片写入零侵入、实现最简。 |
| ② 首页怎么展示 | **在 hero 区与筛选区之间插入一个「热门标签 / 热门分类」卡片** | 典型标签云样式：字体大小按 `use_count` 区间分 4 档；tag 点击行为与现有筛选区完全一致（调用 `doSearch`）。不改主筛选区结构。 |
| ③ 后台是否需要计数 | **新增「使用次数」列 + 默认按 count 排序** | `TagManagementSection` / `CategoryManagementSection` 表格追加一列，配合管理员识别冗余资源。 |

> 放弃方案：实时同步计数（写入链路变重 + 并发竞态 + 删除图片时减计数边界复杂）；每次请求扫一遍 picture 表（大表直接崩）。

---

## 三、存储与数据模型变更

### 3.1 数据库表结构

```sql
ALTER TABLE `tag`     ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT '使用次数（定时任务刷新）';
ALTER TABLE `category` ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT '使用次数（定时任务刷新）';
```

旧脚本 `sql/tag_category_init.sql` 保持可重放（老用户已执行过）；迁移脚本另起 `sql/migrate_20260705_use_count.sql`。

种子数据 `use_count` 由首次任务运行时计算回填，种子 INSERT 里不需要带。

### 3.2 实体层（Entity）

`Tag.java` / `Category.java` 各加一个字段：

```java
private Long useCount;
```

`useCount` 不参与软删除 / 逻辑删除，放在 `updateTime` 同级，数据库默认值 0，MyBatis Plus 不会用 null overwrite（需确保 insert 时不强制非 null 校验）。

### 3.3 VO 层

`TagVO.java` / `CategoryVO.java` 加字段：

```java
private Long useCount;
```

`BeanUtils.copyProperties` 自动从 Entity 搬过来，无需修改 `toVO()` 方法。

---

## 四、后端 Service 层变更

### 4.1 新增接口
`TagService` / `CategoryService`：

```java
/** 批量刷新所有标签/分类的 useCount，从 picture 表 COUNT */
void batchRefreshUsageCounts();

/** 返回热门标签（按 useCount desc 排）*/
List<TagVO> listHotTags(int topN);
```

Category 同理。

### 4.2 实现要点（TagServiceImpl）

- `batchRefreshUsageCounts()`：先 `list(new QueryWrapper<Tag>())` 拿全部标签，对每个标签复用现有 `countByTagName(tagName)`（LIKE `%"tagName"%`），然后 `updateById` 写回。此方法受 `@Transactional` 保护，单次失败回滚这一批。
- tags 是 JSON 数组字符串，所以每个标签都要做一次 LIKE——当前系统标签数量有限（默认 9 + 管理员新增），单次刷新耗时有几十毫秒级，5 分钟一次的频率完全可接受。
- `listHotTags(int topN)`：`QueryWrapper.orderByDesc("use_count").last("LIMIT " + topN)` 把 TOP N 局限在 SQL 里，避免把全表 Tag 拉到内存。

Category 侧 `countByCategoryName` 已是等值匹配 `category = ?`，比标签的性能更好，刷新更快。

### 4.3 现有接口行为微调

- `GET /tag/list/all` 和 `GET /category/list/all` 暂不强行加 count（避免影响现网首页筛选区拉全量字符串的行为），改为 VO 自然带上 count 字段即可（前端不用就不展示，零侵入）。
- `POST /tag/list/page` 和 `POST /category/list/page`（后台分页）排序保留 `useCount` 项，供管理员视图排序。

### 4.4 定时任务

新增 `scheduler/TagCategoryUsageScheduler.java`：

```java
@Scheduled(cron = "0 0/5 * * * ?")   // 每 5 分钟整点触发
@Transactional
public void refreshTagAndCategoryUsage() {
    tagService.batchRefreshUsageCounts();
    categoryService.batchRefreshUsageCounts();
}
```

启动类加 `@EnableScheduling`（仅一处）。**需要考虑并发静默**：5 分钟一次、一次几十毫秒的刷新不可能重叠，不需要分布式锁。打一行 `log.info("Tag/Category 使用次数刷新完成，耗时 {}ms", ...) ` 留可观测性。

> 不引入 XXL-Job / PowerJob：当前项目规模（单实例小规模图库）不值得再拉分布式调度依赖，Spring 内置定时器够用且易运行。

---

## 五、前端变更

### 5.1 主页热门卡片（HomePage.vue）

在 `home-hero` 之后、`filter-panel` 之前插入一个 `<section class="hot-cloud">`：

**数据来源**：`listPictureTagCategoryUsingGet` 返回值扩 `hotTagList: TagVO[]`（已有 id/name/color/useCount）+ `hotCategoryList: CategoryVO[]`。

**渲染逻辑**：
- tag 云：用 `<a-checkable-tag>` 复用现有点击行为；字体大小随 `useCount` 区间分 4 档（xs/sm/md/lg）。建议区间划分参考 min(实际) 落到 min(0) 的线性比例。
- category 栏：在现有分类 tabs 下方追加一行紧凑的横排 `a-tag`，同样点击回到 `doSearch`。

### 5.2 后台管理表格（TagManagementSection / CategoryManagementSection）

- 表格列定义加入 `{ title: '使用次数', dataIndex: 'useCount', width: 120 }`（放在「创建时间」之前）。
- 接口已返回 `useCount` 字段，前端不需要额外请求。
- 默认排序改为 `useCount desc`：`searchParams.sortField = 'useCount'; searchParams.sortOrder = 'descend';`

### 5.3 API 与类型声明

- `typings.d.ts` 的 `TagVO` / `CategoryVO` 加 `useCount?: number`（可选，现有调用方不受影响）。
- `PictureTagCategory` 类型加 `hotTagList?: TagVO[]` 与 `hotCategoryList?: CategoryVO[]`。

---

## 六、边界与异常处理

| 场景 | 处理 |
|---|---|
| 首次上线时 `use_count` 都是 0 | 第一次任务触发后全部刷新；期间首页热榜卡片显示「暂无数据」占位（用 `v-if` 隐藏整个卡片）。 |
| 任务中间抛异常 | `@Transactional` 回滚那一轮，下一轮 5 分钟后重试；`log.error` 留痕。 |
| picture 表 tags JSON 字段变化格式（如手动导数据） | 不影响——通过 `LIKE '%"%tagName%"%'` 识别，即使 JSON 格式微妙变化也仅影响精度，不影响稳定性。 |
| 图片被逻辑删除（`is_delete = 1`） | `countByTagName` 由 `pictureMapper.selectCount` 执行，MyBatis Plus 的 `@TableLogic` 会自动拼 `is_delete = 0`，所以不会计入被软删的图片——**行为正确**。 |
| 同一个 picture 被同时多个标签包含 | 每个标签独立 COUNT，互不影响。 |
| 分类/标签 total 数上千 | 当前刷新实现对每个 row 一次 LIKE，千级 × 毫秒 ≈ 秒级；仍可接受，暂不需要进一步聚合优化。 |

---

## 七、风险与后续优化

1. **JSON LIKE 性能**：目前 tag 数量有限（9 + 管理员少量新增）可以接受；未来若突破千级可改为定时任务里一次性 SQL 拉出全部 picture 的 tags 在内存聚合（`GROUP BY` 理论上不可行因为 tags 列是 JSON 数组，只能在 service 层遍历聚合）。
2. **多实例部署**：如果未来会多实例部署，需给定时任务加 `@SchedulerLock`（ShedLock）或改为 XXL-Job，避免重复刷新。当前单实例不考虑。
3. **热门排序时间窗口**：当前是全量使用次数（从建站起）。未来可考虑「最近 7 天热门」等时间窗口，本期不做。
4. **缓存**：`GET /tag_category` 返回的 tagList/categoryList 原来就走 Redis 缓存；hotTagList/hotCategoryList 也复用同一 key + TTL（建议 5 分钟），与定时任务频率一致。

---

## 八、验收清单

- [ ] 执行 `sql/migrate_20260705_use_count.sql` 后 `tag` 与 `category` 表出现 `use_count` 列
- [ ] 后端启动后日志能看到每 5 分钟一次的刷新日志
- [ ] 等待至多 5 分钟后数据库 `use_count` 列已被正确写入真实使用次数
- [ ] `GET /tag/list/all` 返回的 VO 包含 `useCount` 字段
- [ ] `POST /tag/list/page?sortField=useCount&sortOrder=descend` 能按使用次数倒序排序
- [ ] 首页 hero 下方出现「热门标签」卡片，字体按 count 分档
- [ ] 标签管理 / 分类管理 tab 表格出现「使用次数」列，并按 count 降序排列
- [ ] 删除标签时 `countByTagName` 与 `use_count` 同步（删除校验继续正确工作，useCount 作为冗余字段下次刷新时重写）
