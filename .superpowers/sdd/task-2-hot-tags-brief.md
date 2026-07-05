# Task 2 brief: Entity / VO / PictureTagCategory add `useCount` and hot-list fields

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 2

**Goal:** Add `private Long useCount;` to `Tag` and `Category` entities; add `private Long useCount;` to `TagVO` and `CategoryVO` (BeanUtils.copyProperties maps them automatically); add `hotTagList: List<TagVO>` and `hotCategoryList: List<CategoryVO>` to `PictureTagCategory`.

**Files (modify, absolute repo paths):**
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java`
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java`
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/TagVO.java`
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/CategoryVO.java`
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/PictureTagCategory.java`

**Constraints:**
- Insert `useCount` field between `updateTime` (or `color` in VOs) and the next field/block declaration.
- Do NOT modify `toVO()` — BeanUtils.copyProperties maps anything with matching name+type.
- `PictureTagCategory` must import `List`, `TagVO`, `CategoryVO` as needed.
- Keep Lombok `@Data` on `PictureTagCategory`.

**Verification:** `cd yu-picture-backend && mvn -q compile` must exit 0.

**Commit message:** `feat(backend): expose useCount on Tag/Category entities/VOs and add hot lists to PictureTagCategory`
