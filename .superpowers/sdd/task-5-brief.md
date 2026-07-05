## Task 5: Tag / Category Controller + 改造 PictureController.tag_category

**Files:**
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/TagController.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/CategoryController.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java`

- [ ] **Step 1: 编写 TagController**

```java
package com.yupi.yupicturebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.yupicturebackend.annotation.AuthCheck;
import com.yupi.yupicturebackend.common.BaseResponse;
import com.yupi.yupicturebackend.common.DeleteRequest;
import com.yupi.yupicturebackend.common.ResultUtils;
import com.yupi.yupicturebackend.constant.UserConstant;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.model.dto.tag.TagAddRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagEditRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagQueryRequest;
import com.yupi.yupicturebackend.model.vo.TagVO;
import com.yupi.yupicturebackend.service.TagService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/tag")
public class TagController {

    @Resource
    private TagService tagService;

    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> addTag(@RequestBody TagAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(tagService.addTag(req));
    }

    @PostMapping("/edit")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> editTag(@RequestBody TagEditRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(tagService.editTag(req));
    }

    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteTag(@RequestBody DeleteRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(tagService.deleteTag(req.getId()));
    }

    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<TagVO>> listTagByPage(@RequestBody TagQueryRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(tagService.listTagByPage(req));
    }

    @GetMapping("/list/all")
    public BaseResponse<List<TagVO>> listAllTags() {
        return ResultUtils.success(tagService.listAllTags());
    }
}
```

- [ ] **Step 2: 编写 CategoryController**

```java
package com.yupi.yupicturebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.yupicturebackend.annotation.AuthCheck;
import com.yupi.yupicturebackend.common.BaseResponse;
import com.yupi.yupicturebackend.common.DeleteRequest;
import com.yupi.yupicturebackend.common.ResultUtils;
import com.yupi.yupicturebackend.constant.UserConstant;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.model.dto.category.CategoryAddRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryEditRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryQueryRequest;
import com.yupi.yupicturebackend.model.vo.CategoryVO;
import com.yupi.yupicturebackend.service.CategoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/category")
public class CategoryController {

    @Resource
    private CategoryService categoryService;

    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> addCategory(@RequestBody CategoryAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(categoryService.addCategory(req));
    }

    @PostMapping("/edit")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> editCategory(@RequestBody CategoryEditRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(categoryService.editCategory(req));
    }

    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteCategory(@RequestBody DeleteRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(categoryService.deleteCategory(req.getId()));
    }

    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<CategoryVO>> listCategoryByPage(@RequestBody CategoryQueryRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(categoryService.listCategoryByPage(req));
    }

    @GetMapping("/list/all")
    public BaseResponse<List<CategoryVO>> listAllCategories() {
        return ResultUtils.success(categoryService.listAllCategories());
    }
}
```

- [ ] **Step 3: 改造 PictureController.tag_category**

在 `PictureController.java` 中：

1. 移除 `List<String> tagList = Arrays.asList(...)` 的硬编码行（保留 import 中 `List`）
2. 在现有的 `@Resource private UserService userService;` 后面追加两个依赖注入：

```java
@Resource
private TagService tagService;

@Resource
private CategoryService categoryService;
```

3. 替换 `tag_category` 方法体：

```java
@GetMapping("/tag_category")
public BaseResponse<PictureTagCategory> listPictureTagCategory() {
    PictureTagCategory pictureTagCategory = new PictureTagCategory();
    pictureTagCategory.setTagList(
            tagService.listAllTags().stream().map(TagVO::getName).collect(Collectors.toList()));
    pictureTagCategory.setCategoryList(
            categoryService.listAllCategories().stream().map(CategoryVO::getName).collect(Collectors.toList()));
    return ResultUtils.success(pictureTagCategory);
}
```

并检查 import 是否齐全（`java.util.stream.Collectors`、`TagService`、`CategoryService`、`TagVO`、`CategoryVO`），以及删掉不再需要的 `Arrays` / `List` import（保留 `java.util.List`）。

- [ ] **Step 4: 编译验证**

```bash
cd yu-picture-backend && ./mvnw -q -DskipTests compile
```

期望：BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/TagController.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/CategoryController.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/controller/PictureController.java
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(backend): Tag/Category Controller，改造 tag_category 接口走 DB 查询"
```

---

