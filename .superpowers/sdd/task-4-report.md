# Task 4 Report — Service Layer (Tag/Category CRUD)

## Status: DONE

## SHA
`6429455` on branch `main`

## Summary
Implemented the service layer for tag & category dynamic management, including delete-protection by scanning picture references.

## Changes

### Modified
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureService.java` — added `countByTagName(String)` and `countByCategoryName(String)` interface methods
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/PictureServiceImpl.java` — added corresponding implementations (tag uses `LIKE '%"tagName"%'` JSON match; category uses simple `EQ`)

### Created
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java` — interface: add/edit/delete/listByPage/listAll/countByTagName
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java` — interface: add/edit/delete/listByPage/listAll/countByCategoryName
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java` — impl, injects `PictureMapper` directly to avoid circular dep
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java` — impl, injects `PictureMapper` directly to avoid circular dep

## Key design choices
- **No circular dependency**: TagServiceImpl and CategoryServiceImpl inject `PictureMapper` directly instead of `PictureService`. They are mappers of the same layer so this is safe (matches the brief exactly).
- **Delete protection**: `deleteTag`/`deleteCategory` query usage via `countByTagName`/`countByCategoryName`, throw `OPERATION_ERROR` when in use, surface the count in the error message.
- **Precise tag query**: `qw.like("tags", "\"" + tagName + "\"")` so `"热门"` only matches `"热门"` in JSON array, not `"超热门"`.
- **Category simple equality**: plain VARCHAR column, uses `qw.eq("category", categoryName)`.
- **Name uniqueness**: validated on add; on edit, only re-checked when the name actually changes.
- **Color default**: `#1677ff` for both tag and category when blank.
- **List paging/sorting**: mirrors the existing pattern (conditional like + conditional orderBy).

## Verification
- `./mvnw -DskipTests clean compile` → **BUILD SUCCESS** (147 source files compiled; only pre-existing deprecation/unrelated warnings)
- All referenced types (Request DTOs, VO `toVO()`, entities, mappers) confirmed to exist before writing.

## Self-review notes
- **Caught typo during write**: initially wrote `typeName` instead of `tagName` in `TagServiceImpl.countByTagName`; fixed immediately after.
- All imports match existing project conventions (`cn.hutool.core.util.StrUtil`, `jakarta.annotation.Resource`, `@Service`, etc.).
- Added `@Override` to PictureServiceImpl additions consistent with surrounding code.
- Sort order convention matches existing code base (`"ascend"` check → ascending).

## Files (absolute paths)
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\PictureService.java`
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\impl\PictureServiceImpl.java`
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\TagService.java`
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\CategoryService.java`
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\impl\TagServiceImpl.java`
- `E:\CodeProject\JavaCareerLadder\cnblue-picture\yu-picture-backend\src\main\java\com\yupi\yupicturebackend\service\impl\CategoryServiceImpl.java`
