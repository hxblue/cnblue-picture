## Task 4: Tag / Category Service 接口与实现

**Files:**
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureService.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java`

本任务引入一个小的服务层耦合：TagService 需要查 Picture 表来判断占用。为了不反向在 Tag 中注入 PictureService（循环依赖风险），我们改为**直接在 TagServiceImpl 内注入 PictureMapper**。旧版的 PictureServiceImpl 已经注入了 `TagMapper`，反过来 TagServiceImpl 只注入 `PictureMapper` 是安全的（它们属于同级）。

- [ ] **Step 1: 在 PictureService 上新增 `countTagUsage` / `countCategoryUsage`

修改 `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureService.java` 接口：

```java
/**
 * 统计引用某标签名称的图片数
 */
long countByTagName(String tagName);

/**
 * 统计引用某分类名称的图片数
 */
long countByCategoryName(String categoryName);
```

修改 `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/PictureServiceImpl.java`，追加两个实现：

```java
@Override
public long countByTagName(String tagName) {
    if (StrUtil.isBlank(tagName)) return 0;
    QueryWrapper<Picture> qw = new QueryWrapper<>();
    qw.like("tags", "\"" + tagName + "\"");
    return this.count(qw);
}

@Override
public long countByCategoryName(String categoryName) {
    if (StrUtil.isBlank(categoryName)) return 0;
    QueryWrapper<Picture> qw = new QueryWrapper<>();
    qw.eq("category", categoryName);
    return this.count(qw);
}
```

- [ ] **Step 2: 编写 TagService 接口**

```java
package com.yupi.yupicturebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.model.dto.tag.TagAddRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagEditRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagQueryRequest;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.vo.TagVO;

import java.util.List;

public interface TagService extends IService<Tag> {
    boolean addTag(TagAddRequest req);
    boolean editTag(TagEditRequest req);
    boolean deleteTag(Long id);
    Page<TagVO> listTagByPage(TagQueryRequest req);
    List<TagVO> listAllTags();
    long countByTagName(String tagName);
}
```

- [ ] **Step 3: 编写 CategoryService 接口**

```java
package com.yupi.yupicturebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.model.dto.category.CategoryAddRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryEditRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryQueryRequest;
import com.yupi.yupicturebackend.model.entity.Category;
import com.yupi.yupicturebackend.model.vo.CategoryVO;

import java.util.List;

public interface CategoryService extends IService<Category> {
    boolean addCategory(CategoryAddRequest req);
    boolean editCategory(CategoryEditRequest req);
    boolean deleteCategory(Long id);
    Page<CategoryVO> listCategoryByPage(CategoryQueryRequest req);
    List<CategoryVO> listAllCategories();
    long countByCategoryName(String categoryName);
}
```

- [ ] **Step 4: 编写 TagServiceImpl**

```java
package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.mapper.TagMapper;
import com.yupi.yupicturebackend.model.dto.tag.TagAddRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagEditRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagQueryRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.vo.TagVO;
import com.yupi.yupicturebackend.service.TagService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    @Resource
    private PictureMapper pictureMapper;

    @Override
    public boolean addTag(TagAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Tag existing = this.getOne(new QueryWrapper<Tag>().eq("name", name));
        ThrowUtils.throwIf(existing != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        Tag tag = new Tag();
        tag.setName(name);
        tag.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        return this.save(tag);
    }

    @Override
    public boolean editTag(TagEditRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Tag existing = this.getById(req.getId());
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");
        // 改名时校验唯一
        if (!name.equals(existing.getName())) {
            Tag conflict = this.getOne(new QueryWrapper<Tag>().eq("name", name));
            ThrowUtils.throwIf(conflict != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        }
        existing.setName(name);
        if (req.getColor() != null) {
            existing.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        }
        return this.updateById(existing);
    }

    @Override
    public boolean deleteTag(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Tag existing = this.getById(id);
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");
        long usage = countByTagName(existing.getName());
        ThrowUtils.throwIf(usage > 0, ErrorCode.OPERATION_ERROR,
                "该标签已被 " + usage + " 张图片使用，无法删除");
        return this.removeById(id);
    }

    @Override
    public Page<TagVO> listTagByPage(TagQueryRequest req) {
        long current = req.getCurrent();
        long size = req.getPageSize();
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(req.getName()), "name", req.getName());
        qw.orderBy(StrUtil.isNotEmpty(req.getSortField()),
                "ascend".equals(req.getSortOrder()),
                req.getSortField());
        Page<Tag> page = this.page(new Page<>(current, size), qw);
        Page<TagVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<TagVO> records = page.getRecords().stream().map(TagVO::toVO).collect(Collectors.toList());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public List<TagVO> listAllTags() {
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        qw.orderByAsc("createTime");
        return this.list(qw).stream().map(TagVO::toVO).collect(Collectors.toList());
    }

    @Override
    public long countByTagName(String tagName) {
        if (StrUtil.isBlank(tagName)) return 0;
        QueryWrapper<Picture> qw = new QueryWrapper<>();
        qw.like("tags", "\"" + tagName + "\"");
        return pictureMapper.selectCount(qw);
    }
}
```

- [ ] **Step 5: 编写 CategoryServiceImpl**

```java
package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.mapper.CategoryMapper;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.category.CategoryAddRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryEditRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryQueryRequest;
import com.yupi.yupicturebackend.model.entity.Category;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.vo.CategoryVO;
import com.yupi.yupicturebackend.service.CategoryService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Resource
    private PictureMapper pictureMapper;

    @Override
    public boolean addCategory(CategoryAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Category existing = this.getOne(new QueryWrapper<Category>().eq("name", name));
        ThrowUtils.throwIf(existing != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        Category category = new Category();
        category.setName(name);
        category.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        return this.save(category);
    }

    @Override
    public boolean editCategory(CategoryEditRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Category existing = this.getById(req.getId());
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");
        if (!name.equals(existing.getName())) {
            Category conflict = this.getOne(new QueryWrapper<Category>().eq("name", name));
            ThrowUtils.throwIf(conflict != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        }
        existing.setName(name);
        if (req.getColor() != null) {
            existing.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        }
        return this.updateById(existing);
    }

    @Override
    public boolean deleteCategory(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Category existing = this.getById(id);
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");
        long usage = countByCategoryName(existing.getName());
        ThrowUtils.throwIf(usage > 0, ErrorCode.OPERATION_ERROR,
                "该分类已被 " + usage + " 张图片使用，无法删除");
        return this.removeById(id);
    }

    @Override
    public Page<CategoryVO> listCategoryByPage(CategoryQueryRequest req) {
        long current = req.getCurrent();
        long size = req.getPageSize();
        QueryWrapper<Category> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(req.getName()), "name", req.getName());
        qw.orderBy(StrUtil.isNotEmpty(req.getSortField()),
                "ascend".equals(req.getSortOrder()),
                req.getSortField());
        Page<Category> page = this.page(new Page<>(current, size), qw);
        Page<CategoryVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<CategoryVO> records = page.getRecords().stream().map(CategoryVO::toVO).collect(Collectors.toList());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public List<CategoryVO> listAllCategories() {
        QueryWrapper<Category> qw = new QueryWrapper<>();
        qw.orderByAsc("createTime");
        return this.list(qw).stream().map(CategoryVO::toVO).collect(Collectors.toList());
    }

    @Override
    public long countByCategoryName(String categoryName) {
        if (StrUtil.isBlank(categoryName)) return 0;
        QueryWrapper<Picture> qw = new QueryWrapper<>();
        qw.eq("category", categoryName);
        return pictureMapper.selectCount(qw);
    }
}
```

- [ ] **Step 6: 编译验证**

```bash
cd yu-picture-backend && ./mvnw -q -DskipTests compile
```

期望：BUILD SUCCESS（警告可忽略）

- [ ] **Step 7: 提交**

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/TagService.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/CategoryService.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/PictureService.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/CategoryServiceImpl.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/PictureServiceImpl.java
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(backend): Tag/Category Service CRUD 实现，删除保护扫描 picture 引用"
```

---

