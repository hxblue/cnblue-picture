# Task 3 Report: Tag / Category DTO + VO

**Status:** ✅ Completed
**SHA:** 116efd9

## Files Created (8 total)

All created under `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/`:

1. `model/dto/tag/TagAddRequest.java` — fields: `name`, `color`
2. `model/dto/tag/TagEditRequest.java` — fields: `id`, `name`, `color`
3. `model/dto/tag/TagQueryRequest.java` — extends `PageRequest`, field: `name`, `@EqualsAndHashCode(callSuper = true)`
4. `model/dto/category/CategoryAddRequest.java` — fields: `name`, `color`
5. `model/dto/category/CategoryEditRequest.java` — fields: `id`, `name`, `color`
6. `model/dto/category/CategoryQueryRequest.java` — extends `PageRequest`, field: `name`, `@EqualsAndHashCode(callSuper = true)`
7. `model/vo/TagVO.java` — `id`, `name`, `color`, `createTime`, static `toVO(Tag)` with null-guard + `BeanUtils.copyProperties`
8. `model/vo/CategoryVO.java` — `id`, `name`, `color`, `createTime`, static `toVO(Category)` with null-guard + `BeanUtils.copyProperties`

## Verification

All file contents matched the brief byte-for-byte. Commit message matches exactly:
`feat(backend): 添加 Tag/Category DTO 与 VO`

8 files changed, 106 insertions.
