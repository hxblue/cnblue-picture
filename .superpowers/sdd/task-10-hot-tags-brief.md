# Task 10 brief: Admin tables add useCount column + default sort useCount desc

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 10

**Goal:** In both `TagManagementSection.vue` and `CategoryManagementSection.vue`:
1. Add column `{ title: '使用次数', dataIndex: 'useCount', width: 120, sorter: true }` between `name` and `createTime`.
2. Default sort: `sortField: 'useCount', sortOrder: 'descend'`.
3. Render `{{ record.useCount ?? 0 }}` for the new column.

**Files (modify):**
- `yu-picture-frontend/src/pages/admin/TagManagementSection.vue`
- `yu-picture-frontend/src/pages/admin/CategoryManagementSection.vue`

**Note:** `API.TagQueryRequest.sortField` is string, so `'useCount'` is a valid value without further backend changes. The existing dynamic `qw.orderBy(req.getSortField())` in `listTagByPage` already passes arbitrary column names through.

**Verification:**
1. `cd yu-picture-frontend && npx vue-tsc --noEmit` — exit 0.
2. Manual (optional): log in as admin, open `/admin/pictureManage` → tag or category tab, verify column "使用次数" appears and rows order by it descending.

**Commit message:** `feat(frontend): tag/category admin tables add useCount column with default useCount desc sort`
