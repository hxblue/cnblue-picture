# Hot Tags / Hot Categories implementation plan
> **For agentic workers:** REQUIRED SUPERPOWER: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax.

**Goal:** Add a `use_count` counter to `tag` and `category`, populate it with a 5-minute `@Scheduled` job that re-counts from the `picture` table, expose TOP-N hot tags/categories on the homepage between the hero and the main filter, and surface `use_count` as a sortable default-descending column in the admin tag/category tables.

**Architecture:** Additive only. `use_count` is redundant denormalized cache column kept fresh by a Spring cron job (`@Scheduled(cron = "0 0/5 * * * ?")`). No write-time triggers, no new routes, no cache-key changes. Backend: Entity -> VO -> Service -> Controller + scheduler class and `@EnableScheduling` on app class. Frontend: existing api/hook, homepage hero-adjacent cloud, admin extra column plus default sort.

**Tech Stack:** Spring Boot 3.5, MyBatis Plus 3.5, MySQL 8, `@Scheduled`, cron `0 0/5 * * * ?`, Vue 3 `<script setup lang="ts">`, TypeScript ~5.6, ant-design-vue 4, `vue-tsc --noEmit`, `mvn -q compile`.

## Global Constraints

- Scope creep is forbidden: only touch files that directly support "show hot tags/categories on homepage + show usage count in admin UI + populate counts via scheduled job". No unrelated refactors.
- `yu-picture-backend-ddd` gets ZERO changes - it is a separate, newer backend module that is out of scope.
- Existing `/tag/list/all`, `/tag/list/page`, `/category/list/all`, `/category/list/page` endpoints MUST continue to work (default sort by createTime) - callers depend on them. New sort option for useCount is additive only.
- New `use_count` column has default 0, NOT NULL. Entity field `useCount` Long nullable at Java level.
- Frontend TS must compile: `cd yu-picture-frontend && npx vue-tsc --noEmit`. Breaking existing types -> fail.
- Backend must compile: `cd yu-picture-backend && mvn -q compile`.
- Commit each task atomically. Commit message starts with `feat(backend):`, `feat(frontend):`, `feat(sql):`, `feat(scheduler):` as appropriate.
- Git user: system default.

---

### Task 1 - SQL migration: add `use_count`

**Files:**
- Create: `sql/migrate_20260705_use_count.sql`

**Interfaces:**
- Consumes: nothing
- Produces: `use_count BIGINT NOT NULL DEFAULT 0` on `tag` and `category` tables

- [ ] Step 1: Create `sql/migrate_20260705_use_count.sql` with content:

```sql
-- =================================================================--
-- Migration: add usage-count columns (denormalized, refreshed by scheduler)
-- Date: 2026-07-05
-- =================================================================--
ALTER TABLE `tag`
  ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT "usage count (refreshed by scheduler)";
ALTER TABLE `category`
  ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT "usage count (refreshed by scheduler)";
```

- [ ] Step 2: Apply the script to local MySQL (`yupicture` DB, credentials per application.yml):

```bash
mysql -u root -p yupicture < sql/migrate_20260705_use_count.sql
```

- [ ] Step 3: Verify the columns exist:

```sql
DESCRIBE tag;
DESCRIBE category;
-- Expected: use_count | bigint | NO | | 0 |
```

- [ ] Step 4: Commit:

```bash
git add sql/migrate_20260705_use_count.sql
git commit -m "feat(sql): add use_count columns to tag/category"
```

---

### Task 2 - Entity / VO / PictureTagCategory add `useCount` and hot-list fields

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/TagVO.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/CategoryVO.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/PictureTagCategory.java`

**Interfaces:**
- Consumes: `use_count` column (Task 1)
- Produces: `useCount` field copied automatically by `BeanUtils.copyProperties` inside `TagVO.toVO` and `CategoryVO.toVO`; `PictureTagCategory` also carries `List<TagVO> hotTagList` and `List<CategoryVO> hotCategoryList`

- [ ] Step 1: In `Tag.java` insert `private Long useCount;` between `private Date updateTime;` and `@TableLogic`. After edit that block should look like:

```java
    private Date updateTime;
    private Long useCount;
    @TableLogic
    private Integer isDelete;
```

- [ ] Step 2: Identical edit in `Category.java` (same location, same exact field declaration).

- [ ] Step 3: In `TagVO.java` insert `private Long useCount;` between `color` and `createTime`. Do NOT touch `toVO()` - `BeanUtils.copyProperties` maps the new field automatically.

- [ ] Step 4: Identical edit in `CategoryVO.java`.

- [ ] Step 5: In `PictureTagCategory.java` add two fields. Result:

```java
@Data
public class PictureTagCategory {
    private List<String> tagList;
    private List<String> categoryList;
    private List<TagVO> hotTagList;
    private List<CategoryVO> hotCategoryList;
}
```

- [ ] Step 6: Compile to verify.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 7: Commit atomically:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/TagVO.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/CategoryVO.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/PictureTagCategory.java
git commit -m "feat(backend): expose useCount on Tag/Category entities/VOs and add hot lists to PictureTagCategory"
```

---

### Task 3 - TagService / CategoryService declare `batchRefreshUsageCounts` and `listHot*`

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java`

**Interfaces:**
- Consumes: `TagVO`/`CategoryVO` with `useCount` (Task 2)
- Produces: three method signatures consumed by Tasks 4/5 (implementations) and Task 6 (scheduler)
  - `void batchRefreshUsageCounts()` (on both services)
  - `List<TagVO> listHotTags(int topN)`
  - `List<CategoryVO> listHotCategories(int topN)`

- [ ] Step 1: Add the following two methods to the body of `TagService.java` after `long countByTagName(String tagName);`:

```java
/** Refresh every tag useCount from the picture.tags JSON column. Transactional at ServiceImpl level. */
void batchRefreshUsageCounts();

/** Return the top-N tags sorted by use_count DESC, LIMIT applied in SQL. */
List<TagVO> listHotTags(int topN);
```

- [ ] Step 2: Add the matching two methods to `CategoryService.java` after `long countByCategoryName(String categoryName);`:

```java
/** Refresh every category useCount from the picture.category column. Transactional at ServiceImpl level. */
void batchRefreshUsageCounts();

/** Return the top-N categories sorted by use_count DESC, LIMIT applied in SQL. */
List<CategoryVO> listHotCategories(int topN);
```

- [ ] Step 3: Compile -- expect missing-implementation errors on the two ServiceImpls only. Confirm no other source errors on controllers or mappers.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 4: Commit:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java
git commit -m "feat(backend): Tag/Category services declare batchRefreshUsageCounts and listHot*(int topN)"
```

---

### Task 4 - TagServiceImpl implements the new methods

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java`

**Interfaces:**
- Consumes: `TagService` contract (Task 3), existing `countByTagName(String)`
- Produces: `void batchRefreshUsageCounts()`, `List<TagVO> listHotTags(int topN)`

- [ ] Step 1: In the existing import block of `TagServiceImpl.java` confirm `Slf4j` and `Transactional` are imported. If either is missing, add it (never duplicate):

```java
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
```

- [ ] Step 2: Add `@Slf4j` annotation directly above `@Service`. The top of the class should read:

```java
@Slf4j
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {
```

- [ ] Step 3: Insert the class-level constant after the `@Resource` field declarations (before the first `@Override`):

```java
private static final int HOT_TOP_N = 20;
```

- [ ] Step 4: Append the two method implementations at the end of the class body (immediately before the final closing `}`):

```java
@Override
@Transactional(rollbackFor = Exception.class)
public void batchRefreshUsageCounts() {
    long start = System.currentTimeMillis();
    List<Tag> all = this.list(new QueryWrapper<Tag>());
    int updated = 0;
    for (Tag tag : all) {
        long usage = countByTagName(tag.getName());
        if (usage != tag.getUseCount()) {
            tag.setUseCount(usage);
            this.updateById(tag);
            updated++;
        }
    }
    log.info("Tag useCount refresh done, total={}, updated={}, cost={}ms",
            all.size(), updated, System.currentTimeMillis() - start);
}

@Override
public List<TagVO> listHotTags(int topN) {
    if (topN <= 0) {
        topN = HOT_TOP_N;
    }
    QueryWrapper<Tag> qw = new QueryWrapper<>();
    qw.orderByDesc("use_count").last("LIMIT " + topN);
    return this.list(qw).stream().map(TagVO::toVO).collect(Collectors.toList());
}
```

- [ ] Step 5: Compile.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 6: Commit:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java
git commit -m "feat(backend): TagServiceImpl implements batchRefreshUsageCounts + listHotTags(TOP 20) driven by use_count"
```

---

### Task 5 - CategoryServiceImpl implements the new methods

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java`

**Interfaces:**
- Consumes: `CategoryService` contract (Task 3), existing `countByCategoryName(String)`
- Produces: `void batchRefreshUsageCounts()`, `List<CategoryVO> listHotCategories(int topN)`

- [ ] Step 1: Ensure imports `Slf4j` and `Transactional` are present (check existing import block, add only if missing, never duplicate).

- [ ] Step 2: Add `@Slf4j` above `@Service`.

- [ ] Step 3: Add the constant after the `@Resource` fields:

```java
private static final int HOT_TOP_N = 20;
```

- [ ] Step 4: Append at end of class body:

```java
@Override
@Transactional(rollbackFor = Exception.class)
public void batchRefreshUsageCounts() {
    long start = System.currentTimeMillis();
    List<Category> all = this.list(new QueryWrapper<Category>());
    int updated = 0;
    for (Category category : all) {
        long usage = countByCategoryName(category.getName());
        if (usage != category.getUseCount()) {
            category.setUseCount(usage);
            this.updateById(category);
            updated++;
        }
    }
    log.info("Category useCount refresh done, total={}, updated={}, cost={}ms",
            all.size(), updated, System.currentTimeMillis() - start);
}

@Override
public List<CategoryVO> listHotCategories(int topN) {
    if (topN <= 0) {
        topN = HOT_TOP_N;
    }
    QueryWrapper<Category> qw = new QueryWrapper<>();
    qw.orderByDesc("use_count").last("LIMIT " + topN);
    return this.list(qw).stream().map(CategoryVO::toVO).collect(Collectors.toList());
}
```

- [ ] Step 5: Compile.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 6: Commit:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java
git commit -m "feat(backend): CategoryServiceImpl implements batchRefreshUsageCounts + listHotCategories(TOP 20) driven by use_count"
```

---

### Task 6 - Scheduler class and `@EnableScheduling` on app class

**Files:**
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/scheduler/TagCategoryUsageScheduler.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/YuPictureBackendApplication.java`

**Interfaces:**
- Consumes: `TagService.batchRefreshUsageCounts()`, `CategoryService.batchRefreshUsageCounts()` (Tasks 4 & 5)
- Produces: cron-driven entry point (every 5 minutes, on 0/5/10... mark) with duration INFO logging

- [ ] Step 1: Create the scheduler package directory:

```bash
mkdir -p yu-picture-backend/src/main/java/com/yupi/yupicturebackend/scheduler
```

- [ ] Step 2: Write the file `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/scheduler/TagCategoryUsageScheduler.java`:

```java
package com.yupi.yupicturebackend.scheduler;

import com.yupi.yupicturebackend.service.CategoryService;
import com.yupi.yupicturebackend.service.TagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

@Slf4j
@Component
public class TagCategoryUsageScheduler {

    @Resource
    private TagService tagService;

    @Resource
    private CategoryService categoryService;

    /**
     * Refresh every 5 minutes on the 0/5/10... mark. Work per round << period,
     * so overlap is impossible; no distributed lock needed.
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void refreshTagAndCategoryUsage() {
        long start = System.currentTimeMillis();
        try {
            tagService.batchRefreshUsageCounts();
            categoryService.batchRefreshUsageCounts();
            log.info("Tag/Category useCount refresh done, total cost {}ms",
                    System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("Tag/Category useCount refresh failed after {}ms",
                    System.currentTimeMillis() - start, e);
        }
    }
}
```

- [ ] Step 3: Modify `YuPictureBackendApplication.java`. Add one import near the other `org.springframework.*` imports:

```java
import org.springframework.scheduling.annotation.EnableScheduling;
```

Add the `@EnableScheduling` annotation directly above `@SpringBootApplication`. Result for the annotation block:

```java
@EnableScheduling
@EnableAsync
@SpringBootApplication
@MapperScan("com.yupi.yupicturebackend.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class YuPictureBackendApplication {
```

- [ ] Step 4: Compile.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 5: Commit:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/scheduler/TagCategoryUsageScheduler.java yu-picture-backend/src/main/java/com/yupi/yupicturebackend/YuPictureBackendApplication.java
git commit -m "feat(scheduler): TagCategoryUsageScheduler cron 0 0/5 * * * ? + @EnableScheduling on YuPictureBackendApplication"
```

---

### Task 7 - `PictureController#listPictureTagCategory` populates the hot lists

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java`

**Interfaces:**
- Consumes: `tagService.listHotTags(20)`, `categoryService.listHotCategories(20)` (Tasks 4 & 5), extended `PictureTagCategory` with `hotTagList`/`hotCategoryList` (Task 2)
- Produces: `/picture/tag_category` now returns `hotTagList` and `hotCategoryList` alongside the original `tagList`/`categoryList`

- [ ] Step 1: Replace the existing `listPictureTagCategory` method body in `PictureController.java` with:

```java
@GetMapping("/tag_category")
public BaseResponse<PictureTagCategory> listPictureTagCategory() {
    PictureTagCategory pictureTagCategory = new PictureTagCategory();
    pictureTagCategory.setTagList(
            tagService.listAllTags().stream().map(TagVO::getName).collect(Collectors.toList()));
    pictureTagCategory.setCategoryList(
            categoryService.listAllCategories().stream().map(CategoryVO::getName).collect(Collectors.toList()));
    pictureTagCategory.setHotTagList(tagService.listHotTags(20));
    pictureTagCategory.setHotCategoryList(categoryService.listHotCategories(20));
    return ResultUtils.success(pictureTagCategory);
}
```

- [ ] Step 2: Compile.

```bash
cd yu-picture-backend && mvn -q compile
```

- [ ] Step 3: Commit:

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java
git commit -m "feat(backend): /picture/tag_category returns hotTagList/hotCategoryList alongside existing tagList/categoryList"
```

---

### Task 8 - Frontend typings extend `TagVO` / `CategoryVO` / `PictureTagCategory`

**Files:**
- Modify: `yu-picture-frontend/src/api/typings.d.ts`

**Interfaces:**
- Consumes: Task 2 backend VOs (`useCount`, `hotTagList`, `hotCategoryList`)
- Produces: typed frontend DTOs consumed by Tasks 9 & 10

- [ ] Step 1: In `typings.d.ts`, add `useCount?: number;` to the `TagVO` type (between `color` and `createTime`). Result snippet:

```ts
type TagVO = {
  id?: number;
  name?: string;
  color?: string;
  useCount?: number;
  createTime?: string;
};
```

- [ ] Step 2: Same for `CategoryVO`:

```ts
type CategoryVO = {
  id?: number;
  name?: string;
  color?: string;
  useCount?: number;
  createTime?: string;
};
```

- [ ] Step 3: Add a new `PictureTagCategory` type in the same file if not already present; otherwise extend the existing one. Result:

```ts
type PictureTagCategory = {
  tagList?: string[];
  categoryList?: string[];
  hotTagList?: TagVO[];
  hotCategoryList?: CategoryVO[];
};
```

- [ ] Step 4: Type-check:

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```
Expected: exit 0, no errors.

- [ ] Step 5: Commit:

```bash
git add yu-picture-frontend/src/api/typings.d.ts
git commit -m "feat(frontend): extend TagVO/CategoryVO/PictureTagCategory typings with useCount & hot lists"
```

---

### Task 9 - HomePage hot-tag / hot-category cloud between hero and filter-panel

**Files:**
- Modify: `yu-picture-frontend/src/pages/HomePage.vue`

**Interfaces:**
- Consumes: `PictureTagCategory` with `hotTagList` / `hotCategoryList` (Task 8), existing `doSearch` and `selectedCategory` / `selectedTagList` reactive wiring
- Produces: hot cloud section injected into the homepage

- [ ] Step 1: Add a new `<section>` between `</section>` of `home-hero` and `<section class="filter-panel">`. SFC template block:

```html
<!-- Hot tags / categories: injected right under the hero -->
<section v-if="hotTagList.length || hotCategoryList.length" class="hot-cloud">
  <div class="hot-block">
    <span class="hot-label">热门标签</span>
    <a-space :size="[8, 8]" wrap>
      <a-checkable-tag
        v-for="tag in hotTagList"
        :key="tag.id"
        :checked="selectedTagList[tagList.indexOf(tag.name)]"
        @change="doSearch"
      >
        <a-tag :color="tag.color || undefined" class="hot-tag">
          {{ tag.name }}
          <span class="hot-count">{{ tag.useCount ?? 0 }}</span>
        </a-tag>
      </a-checkable-tag>
    </a-space>
  </div>

  <div class="hot-block">
    <span class="hot-label">热门分类</span>
    <a-space :size="[8, 8]" wrap">
      <a-tag
        v-for="cat in hotCategoryList"
        :key="cat.id"
        :color="cat.color || undefined"
        class="hot-cat"
        @click="selectedCategory = cat.name; doSearch()"
      >
        {{ cat.name }}
        <span class="hot-count">{{ cat.useCount ?? 0 }}</span>
      </a-tag>
    </a-space>
  </div>
</section>
```

- [ ] Step 2: Add reactive state into `<script setup>`:

```ts
const hotTagList = ref<API.TagVO[]>([])
const hotCategoryList = ref<API.CategoryVO[]>([])
```

- [ ] Step 3: Populate the refs inside `getTagCategoryOptions`. After the existing `categoryList.value = ...` line, add:

```ts
hotTagList.value = res.data.data.hotTagList ?? []
hotCategoryList.value = res.data.data.hotCategoryList ?? []
```

- [ ] Step 4: Append scoped styles at the end of the existing `<style scoped>` block:

```css
.hot-cloud {
  margin-top: 24px;
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(31, 35, 33, 0.08);
  border-radius: 8px;
  box-shadow: 0 12px 34px rgba(31, 35, 33, 0.06);
}
.hot-block {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}
.hot-block + .hot-block {
  margin-top: 12px;
}
.hot-label {
  padding-top: 10px;
  color: #2b302e;
  font-size: 13px;
  font-weight: 700;
}
.hot-count {
  margin-left: 6px;
  font-size: 11px;
  font-weight: 600;
  color: rgba(0, 0, 0, 0.45);
}
#homePage :deep(.hot-tag .ant-tag) {
  margin: 0;
}
#homePage :deep(.hot-cat) {
  cursor: pointer;
}
@media (max-width: 640px) {
  .hot-block {
    grid-template-columns: 1fr;
    gap: 8px;
  }
  .hot-label {
    padding-top: 0;
  }
}
```

- [ ] Step 5: Type-check:

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```
Expected: exit 0, no errors.

- [ ] Step 6: Commit:

```bash
git add yu-picture-frontend/src/pages/HomePage.vue
git commit -m "feat(frontend): homepage hot-tag & hot-category cloud between hero and filter"
```

---

### Task 10 - Admin tag/category management tables: `useCount` column + default sort `useCount desc`

**Files:**
- Modify: `yu-picture-frontend/src/pages/admin/TagManagementSection.vue`
- Modify: `yu-picture-frontend/src/pages/admin/CategoryManagementSection.vue`

**Interfaces:**
- Consumes: `API.TagVO.useCount` / `API.CategoryVO.useCount` (Task 8)
- Produces: admin tables that surface usage count

- [ ] Step 1: In `TagManagementSection.vue`, add a `useCount` column to the `columns` array (immediately before the `createTime` column entry):

```ts
{ title: '使用次数', dataIndex: 'useCount', width: 120, sorter: true },
```

Final first four columns:

```ts
const columns = [
  { title: 'ID', dataIndex: 'id', width: 80 },
  { title: '名称', dataIndex: 'name' },
  { title: '使用次数', dataIndex: 'useCount', width: 120, sorter: true },
  { title: '创建时间', dataIndex: 'createTime' },
  { title: '操作', key: 'action', width: 160 },
]
```

- [ ] Step 2: In `TagManagementSection.vue`, change the default sort to `useCount desc`:

```ts
const searchParams = reactive<API.TagQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'useCount',
  sortOrder: 'descend',
})
```

- [ ] Step 3: In `TagManagementSection.vue`, render `useCount` as a number in the body-cell slot — add the following `template` block inside `<a-table>` (right after the existing `#bodyCell` block is opened):

```html
<template v-else-if="column.dataIndex === 'useCount'">
  {{ record.useCount ?? 0 }}
</template>
```

The chain inside `#bodyCell` becomes:

```html
<template v-if="column.dataIndex === 'name'">
  ...
</template>
<template v-else-if="column.dataIndex === 'useCount'">
  {{ record.useCount ?? 0 }}
</template>
<template v-else-if="column.dataIndex === 'createTime'">
  ...
</template>
<template v-else-if="column.key === 'action'">
  ...
</template>
```

- [ ] Step 4: Apply Steps 1-3 identically to `CategoryManagementSection.vue` (dataIndex `useCount`, default sort `useCount desc`, render).

- [ ] Step 5: Verify TagQueryRequest / CategoryQueryRequest in `typings.d.ts` accept `sortField?: string` (or widen). If they extend `PageRequest`, the inherited `sortField` will already allow any string — no change needed. Confirm by running:

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```
Expected: exit 0.

- [ ] Step 6: Verify the `useCount` sort key is honoured by the backend `listTagByPage` / `listCategoryByPage` dynamic `orderBy` (Tasks 2/3/4 already support any `sortField` via `qw.orderBy(..., req.getSortField())`). No backend change needed.

- [ ] Step 7: Commit:

```bash
git add yu-picture-frontend/src/pages/admin/TagManagementSection.vue yu-picture-frontend/src/pages/admin/CategoryManagementSection.vue
git commit -m "feat(frontend): tag/category admin tables add useCount column with default useCount desc sort"
```

---

