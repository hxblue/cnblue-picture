# Task 5 brief: CategoryServiceImpl implements the new methods

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 5

**Goal:** Mirror of Task 4 for categories. Same two methods, constant `HOT_TOP_N = 20`. Iterate over all categories, call existing `countByCategoryName(category.getName())`, updateById if changed.

**Files (modify):**
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java`

**Constraints:**
- Add `@Slf4j` if not already on the class.
- Add `org.springframework.transaction.annotation.Transactional` import if not present.
- Use `countByCategoryName(String)` existing private method.

**Verification:** `cd yu-picture-backend && mvn -q compile` — should exit 0 (both Serviceimpls now implement all new methods). If errors remain, resolve before commit.

**Commit message:** `feat(backend): CategoryServiceImpl implements batchRefreshUsageCounts + listHotCategories(TOP 20) driven by use_count`
