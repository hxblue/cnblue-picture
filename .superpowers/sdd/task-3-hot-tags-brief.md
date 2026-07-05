# Task 3 brief: TagService / CategoryService declare new methods

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 3

**Goal:** Add to `TagService` interface: `void batchRefreshUsageCounts();` and `List<TagVO> listHotTags(int topN);`. Same for `CategoryService` with `listHotCategories(int topN);`.

**Files (modify):**
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java`
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java`

**Constraints:**
- Do NOT add default or static method bodies — Service is an interface.
- Place after `countByTagName(String)`.
- Javadoc short, one line each.

**Verification:** `cd yu-picture-backend && mvn -q compile` should now error ONLY at the two ServiceImpl classes that lack the new method bodies. Confirm there are zero OTHER source errors (controllers, mappers, etc still OK). Expected error message includes "does not override abstract method" or "is not abstract" — that is the expected signal for this task, proceed to Task 4.

**Commit message:** `feat(backend): Tag/Category services declare batchRefreshUsageCounts and listHot*(int topN)`
