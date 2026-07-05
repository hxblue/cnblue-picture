# Task 9 brief: Homepage hot-tag / hot-category cloud

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 9

**Goal:** Add a homepage "热门标签 / 热门分类" cloud section between `<section class="home-hero">` and `<section class="filter-panel">`. Data source: `res.data.data.hotTagList` and `res.data.data.hotCategoryList` from `listPictureTagCategoryUsingGet`. Use `<a-checkable-tag>` for tags (wires into `doSearch`) and `<a-tag>` for categories (wires into `selectedCategory = cat.name; doSearch()`). Whole section is `v-if`'d on non-empty hot lists.

**Files (modify):**
- `yu-picture-frontend/src/pages/HomePage.vue`

**Reactive additions:**
- `const hotTagList = ref<API.TagVO[]>([])`
- `const hotCategoryList = ref<API.CategoryVO[]>([])`

**Data population** inside `getTagCategoryOptions`:
```ts
hotTagList.value = res.data.data.hotTagList ?? []
hotCategoryList.value = res.data.data.hotCategoryList ?? []
```

**Exact template + styles:** see Task 9 in the plan doc verbatim. Implement AS IS.

**Verification:**
1. `cd yu-picture-frontend && npx vue-tsc --noEmit` — exit 0.
2. Manual (optional, skip if hot backend not running yet): `npm run dev`, visit `/`, hot cards render when backend has non-zero use_count data.

**Commit message:** `feat(frontend): homepage hot-tag & hot-category cloud between hero and filter`
