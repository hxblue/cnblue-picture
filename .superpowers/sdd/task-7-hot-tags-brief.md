# Task 7 brief: PictureController#listPictureTagCategory populates hot lists

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 7

**Goal:** Modify `GET /picture/tag_category` in `PictureController` to also set `hotTagList` (top 20 tags by use_count) and `hotCategoryList` (top 20 categories by use_count) on the returned `PictureTagCategory`. The existing `tagList` and `categoryList` continue to be populated.

**Files (modify):**
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java`

**Exact method body to paste:**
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

**Verification:** `cd yu-picture-backend && mvn -q compile` exits 0. Unit test is unnecessary — no logic beyond delegation + JavaBean setters.

**Commit message:** `feat(backend): /picture/tag_category returns hotTagList/hotCategoryList alongside existing tagList/categoryList`
