# Task 5 Report: Tag/Category Controller

## Status: DONE

## What was done

1. **Created** `controller/TagController.java` — Admin CRUD + paginated list + public `GET /tag/list/all` endpoint. All write endpoints use `@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)`.
2. **Created** `controller/CategoryController.java` — Same shape as TagController but for categories under `/category`.
3. **Modified** `controller/PictureController.java`:
   - Replaced hardcoded `Arrays.asList(...)` `tag_category` body with DB-driven version using `tagService.listAllTags()` / `categoryService.listAllCategories()` streaming to `getName()`.
   - Added `@Resource TagService tagService` and `@Resource CategoryService categoryService` injections after the existing `spaceUserAuthManager` field.
   - Imports update: added `CategoryVO`, `TagVO`, `TagService`, `CategoryService`, `java.util.stream.Collectors`; removed unused `java.util.Arrays`; kept `java.util.List`.

## Verification

- `mvnw -DskipTests clean compile` → **BUILD SUCCESS** (149 source files compiled cleanly with only pre-existing deprecation/unchecked warnings).

## Commit

- SHA: `7a909d721cfa77a54dce8418e610473c09d69213`
- Message: `feat(backend): Tag/Category Controller，改造 tag_category 接口走 DB 查询`
- Branch: `main`
- Files changed: 3 (2 additions, 1 edit) — 134 insertions, 5 deletions.
