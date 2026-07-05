# 标签与分类动态管理 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `yu-picture-backend` 新建 `tag` / `category` 两张表与对应的 CRUD 模块，在前端 `yu-picture-frontend` 增加管理员标签/分类管理页面，并改造 `/api/picture/tag_category` 接口改为从数据库读取。

**Architecture:** 传统 Spring Boot + MyBatis Plus 分层（Controller → Service → Mapper → DB）。Tag/Category 相互独立，删除保护通过 `Picture.tags` JSON 字段 LIKE 扫描实现；颜色字段选填，存空字符串时前端回退到 Ant Design 默认样式。

**Tech Stack:** Spring Boot 3.5 + MyBatis Plus 3.5 + MySQL 8 + Vue 3 + TypeScript + Ant Design Vue 4 + Vite 6

## Global Constraints

- 仅修改 `yu-picture-backend`（旧版），不碰 `yu-picture-backend-ddd`
- 前端仅修改 `yu-picture-frontend`
- 图片表 `picture` 字段结构不调整（保留 `category` varchar + `tags` JSON）
- 默认颜色值 `#1677ff`（Ant Design Vue 主色）
- 管理员校验使用现有 `@AuthCheck(mustRole = "admin")` AOP
- 错误码复用 `ErrorCode.PARAMS_ERROR` 与 `ErrorCode.OPERATION_ERROR`
- 颜色字段为空时前端回退到默认样式，不显示 color
- Tag/Category name 长度 1-32 字符，唯一（软删除下仅对未删除唯一，DB UK 在 name 上物理唯一，删除使用逻辑删除）
- DTO 类遵循旧版现有命名：`<Entity>AddRequest`, `<Entity>EditRequest`, `<Entity>QueryRequest`，包路径 `model.dto.tag` / `model.dto.category`
- 数据库文件放在根目录 `sql/` 下

---

## Task 1: SQL 文件

**Files:**
- Create: `sql/tag_category_init.sql`

- [ ] **Step 1: 编写 SQL 文件**

写入 `sql/tag_category_init.sql` 内容：

```sql
-- ============================================
-- 标签 / 分类管理初始化脚本
-- 日期: 2026-07-05
-- 数据库: yu_picture
-- ============================================

CREATE TABLE IF NOT EXISTS `tag` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(64)  NOT NULL                COMMENT '标签名',
  `color`       VARCHAR(16)  DEFAULT '#1677ff'       COMMENT '展示颜色（十六进制）',
  `createTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `isDelete`    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

CREATE TABLE IF NOT EXISTS `category` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(64)  NOT NULL                COMMENT '分类名',
  `color`       VARCHAR(16)  DEFAULT '#1677ff'       COMMENT '展示颜色（十六进制）',
  `createTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `isDelete`    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- 沿用旧接口中硬编码的默认标签 / 分类
INSERT INTO `tag`(`name`) VALUES
('热门'),('搞笑'),('生活'),('高清'),('艺术'),('校园'),('背景'),('简历'),('创意');

INSERT INTO `category`(`name`) VALUES
('模板'),('电商'),('表情包'),('素材'),('海报');
```

- [ ] **Step 2: 提交**

```bash
git add sql/tag_category_init.sql
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(sql): 添加 tag / category 表与初始化数据"
```

---

## Task 2: Tag Entity + Mapper

**Files:**
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/TagMapper.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/CategoryMapper.java`

- [ ] **Step 1: 编写 Tag Entity**

```java
package com.yupi.yupicturebackend.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@TableName(value = "tag")
@Data
public class Tag {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String color;
    private Date createTime;
    private Date updateTime;
    @TableLogic
    private Integer isDelete;
}
```

- [ ] **Step 2: 编写 Category Entity**

```java
package com.yupi.yupicturebackend.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@TableName(value = "category")
@Data
public class Category {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String color;
    private Date createTime;
    private Date updateTime;
    @TableLogic
    private Integer isDelete;
}
```

- [ ] **Step 3: 编写 TagMapper**

```java
package com.yupi.yupicturebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.yupicturebackend.model.entity.Tag;

public interface TagMapper extends BaseMapper<Tag> {
}
```

- [ ] **Step 4: 编写 CategoryMapper**

```java
package com.yupi.yupicturebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.yupicturebackend.model.entity.Category;

public interface CategoryMapper extends BaseMapper<Category> {
}
```

- [ ] **Step 5: 提交**

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/TagMapper.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/CategoryMapper.java
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(backend): 添加 Tag/Category Entity 与 Mapper"
```

---

## Task 3: Tag / Category DTO + VO

**Files:**
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/tag/TagAddRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/tag/TagEditRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/tag/TagQueryRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/category/CategoryAddRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/category/CategoryEditRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/category/CategoryQueryRequest.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/TagVO.java`
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/CategoryVO.java`

- [ ] **Step 1: 编写 Tag DTO**

```java
package com.yupi.yupicturebackend.model.dto.tag;

import lombok.Data;
import java.io.Serializable;

@Data
public class TagAddRequest implements Serializable {
    private String name;
    private String color;
}
```

```java
package com.yupi.yupicturebackend.model.dto.tag;

import lombok.Data;
import java.io.Serializable;

@Data
public class TagEditRequest implements Serializable {
    private Long id;
    private String name;
    private String color;
}
```

```java
package com.yupi.yupicturebackend.model.dto.tag;

import com.yupi.yupicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TagQueryRequest extends PageRequest {
    private String name;
}
```

- [ ] **Step 2: 编写 Category DTO**

```java
package com.yupi.yupicturebackend.model.dto.category;

import lombok.Data;
import java.io.Serializable;

@Data
public class CategoryAddRequest implements Serializable {
    private String name;
    private String color;
}
```

```java
package com.yupi.yupicturebackend.model.dto.category;

import lombok.Data;
import java.io.Serializable;

@Data
public class CategoryEditRequest implements Serializable {
    private Long id;
    private String name;
    private String color;
}
```

```java
package com.yupi.yupicturebackend.model.dto.category;

import com.yupi.yupicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class CategoryQueryRequest extends PageRequest {
    private String name;
}
```

- [ ] **Step 3: 编写 TagVO / CategoryVO**

```java
package com.yupi.yupicturebackend.model.vo;

import com.yupi.yupicturebackend.model.entity.Tag;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import java.util.Date;

@Data
public class TagVO {
    private Long id;
    private String name;
    private String color;
    private Date createTime;

    public static TagVO toVO(Tag tag) {
        if (tag == null) return null;
        TagVO vo = new TagVO();
        BeanUtils.copyProperties(tag, vo);
        return vo;
    }
}
```

```java
package com.yupi.yupicturebackend.model.vo;

import com.yupi.yupicturebackend.model.entity.Category;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import java.util.Date;

@Data
public class CategoryVO {
    private Long id;
    private String name;
    private String color;
    private Date createTime;

    public static CategoryVO toVO(Category category) {
        if (category == null) return null;
        CategoryVO vo = new CategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
```

- [ ] **Step 4: 提交**

```bash
git add yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/tag \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/dto/category \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/TagVO.java \
        yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/vo/CategoryVO.java
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(backend): 添加 Tag/Category DTO 与 VO"
```

---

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

## Task 6: 前端 API 客户端

**Files:**
- Create: `yu-picture-frontend/src/api/tagController.ts`
- Create: `yu-picture-frontend/src/api/categoryController.ts`
- Modify: `yu-picture-frontend/src/api/typings.d.ts`

- [ ] **Step 1: 编写 tagController.ts**

```typescript
// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addTag POST /api/tag/add */
export async function addTagUsingPost(body: API.TagAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editTag POST /api/tag/edit */
export async function editTagUsingPost(body: API.TagEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteTag POST /api/tag/delete */
export async function deleteTagUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listTagByPage POST /api/tag/list/page */
export async function listTagByPageUsingPost(body: API.TagQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageTagVO_>('/api/tag/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllTags GET /api/tag/list/all */
export async function listAllTagsUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListTagVO_>('/api/tag/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
```

- [ ] **Step 2: 编写 categoryController.ts**

```typescript
// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addCategory POST /api/category/add */
export async function addCategoryUsingPost(body: API.CategoryAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editCategory POST /api/category/edit */
export async function editCategoryUsingPost(body: API.CategoryEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteCategory POST /api/category/delete */
export async function deleteCategoryUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listCategoryByPage POST /api/category/list/page */
export async function listCategoryByPageUsingPost(body: API.CategoryQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageCategoryVO_>('/api/category/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllCategories GET /api/category/list/all */
export async function listAllCategoriesUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListCategoryVO_>('/api/category/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
```

- [ ] **Step 3: 在 typings.d.ts 中追加类型**

在 `yu-picture-frontend/src/api/typings.d.ts` 末尾追加以下类型声明：

```typescript
  type TagAddRequest = {
    name?: string
    color?: string
  }

  type TagEditRequest = {
    id?: number
    name?: string
    color?: string
  }

  type TagQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    name?: string
  }

  type TagVO = {
    id?: number
    name?: string
    color?: string
    createTime?: string
  }

  type CategoryAddRequest = {
    name?: string
    color?: string
  }

  type CategoryEditRequest = {
    id?: number
    name?: string
    color?: string
  }

  type CategoryQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    name?: string
  }

  type CategoryVO = {
    id?: number
    name?: string
    color?: string
    createTime?: string
  }

  type BaseResponsePageTagVO_ = {
    code?: number
    data?: { records?: TagVO[], total?: number }
    message?: string
  }

  type BaseResponseListTagVO_ = {
    code?: number
    data?: TagVO[]
    message?: string
  }

  type BaseResponsePageCategoryVO_ = {
    code?: number
    data?: { records?: CategoryVO[], total?: number }
    message?: string
  }

  type BaseResponseListCategoryVO_ = {
    code?: number
    data?: CategoryVO[]
    message?: string
  }
```

- [ ] **Step 4: 提交**

```bash
git add yu-picture-frontend/src/api/tagController.ts \
        yu-picture-frontend/src/api/categoryController.ts \
        yu-picture-frontend/src/api/typings.d.ts
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): Tag/Category 接口类型与 API Client"
```

---

## Task 7: TagManagePage.vue

**Files:**
- Create: `yu-picture-frontend/src/pages/admin/TagManagePage.vue`

注：文件较长，用单个 import 并共享 `a-tag` 组件，遵循与 `UserManagePage.vue` 相同的表格 + modal 模式。

- [ ] **Step 1: 编写 TagManagePage.vue**

```vue
<template>
  <div id="tagManagePage">
    <a-form layout="inline" :model="searchParams" @finish="doSearch">
      <a-form-item label="名称">
        <a-input v-model:value="searchParams.name" placeholder="输入标签名" allow-clear />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">搜索</a-button>
          <a-button type="primary" ghost @click="openCreateModal">新增</a-button>
        </a-space>
      </a-form-item>
    </a-form>
    <div style="margin-bottom: 16px" />
    <a-table
      row-key="id"
      :columns="columns"
      :data-source="dataList"
      :pagination="pagination"
      @change="doTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'name'">
          <a-tag :color="record.color || undefined">{{ record.name }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'createTime'">
          {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a @click="openEditModal(record)">编辑</a>
            <a-popconfirm
              title="确认删除？"
              :disabled="false"
              @confirm="doDelete(record.id)"
            >
              <a-button danger type="link" size="small">删除</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <!-- 新建 / 编辑 表单 modal -->
    <a-modal
      v-model:open="modalOpen"
      :title="editingId ? '编辑标签' : '新增标签'"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="closeModal"
      :confirm-loading="submitting"
    >
      <a-form :model="formState" layout="vertical">
        <a-form-item label="标签名" required>
          <a-input v-model:value="formState.name" placeholder="1-32 字符" :maxlength="32" allow-clear />
        </a-form-item>
        <a-form-item label="颜色（可选，十六进制）">
          <a-input v-model:value="formState.color" placeholder="例如 #1677ff，留空使用默认色" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref, h } from 'vue'
import {
  addTagUsingPost,
  deleteTagUsingPost,
  editTagUsingPost,
  listTagByPageUsingPost,
} from '@/api/tagController.ts'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import type { ColumnsType } from 'ant-design-vue/es/table'

const columns: ColumnsType<API.TagVO> = [
  { title: 'ID', dataIndex: 'id', width: 80 },
  { title: '名称', dataIndex: 'name' },
  { title: '创建时间', dataIndex: 'createTime' },
  { title: '操作', key: 'action', width: 160 },
]

const dataList = ref<API.TagVO[]>([])
const total = ref(0)

const searchParams = reactive<API.TagQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const fetchData = async () => {
  const res = await listTagByPageUsingPost({ ...searchParams })
  if (res.data.code === 0 && res.data.data) {
    dataList.value = res.data.data.records ?? []
    total.value = Number(res.data.data.total ?? 0)
  } else {
    message.error('获取标签失败：' + (res.data.message || '未知错误'))
  }
}

onMounted(fetchData)

const pagination = computed(() => ({
  current: searchParams.current,
  pageSize: searchParams.pageSize,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

const doSearch = () => {
  searchParams.current = 1
  fetchData()
}

const doDelete = async (id: number) => {
  const res = await deleteTagUsingPost({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    fetchData()
  } else {
    message.error('删除失败：' + (res.data.message || '未知错误'))
  }
}

// ---- modal ----
const modalOpen = ref(false)
const submitting = ref(false)
const editingId = ref<number | undefined>(undefined)
const formState = reactive({ name: '', color: '' })

const openCreateModal = () => {
  editingId.value = undefined
  formState.name = ''
  formState.color = ''
  modalOpen.value = true
}

const openEditModal = (record: API.TagVO) => {
  editingId.value = record.id
  formState.name = record.name ?? ''
  formState.color = record.color ?? ''
  modalOpen.value = true
}

const closeModal = () => { modalOpen.value = false }

const onSubmit = async () => {
  if (!formState.name || !formState.name.trim()) {
    message.warning('请输入标签名')
    return
  }
  submitting.value = true
  try {
    const api = editingId.value
      ? editTagUsingPost({ id: editingId.value, name: formState.name, color: formState.color })
      : addTagUsingPost({ name: formState.name, color: formState.color })
    const res = await api
    if (res.data.code === 0) {
      message.success(editingId.value ? '更新成功' : '创建成功')
      closeModal()
      fetchData()
    } else {
      message.error((editingId.value ? '更新失败：' : '创建失败：') + (res.data.message || '未知错误'))
    }
  } finally {
    submitting.value = false
  }
}
</script>
```

> 注：Ant Design Vue 4 中 `a-table` 的 `row-key` 设为字符串 `"id"` 兼容。
> 注 2：`<a-tag :color="record.color || undefined">` 在 color 为空字符串/未设置时自动回退到 Ant Design 默认样式。

- [ ] **Step 2: 类型校验**

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```

期望：类型检查通过（或在 tag/category 之外有既有的类型告警但无 Error）

- [ ] **Step 3: 提交**

```bash
git add yu-picture-frontend/src/pages/admin/TagManagePage.vue
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): 新增标签管理页面 TagManagePage"
```

---

## Task 8: CategoryManagePage.vue

**Files:**
- Create: `yu-picture-frontend/src/pages/admin/CategoryManagePage.vue`

- [ ] **Step 1: 编写 CategoryManagePage.vue**

代码结构与 `TagManagePage.vue` 几乎一致，仅标签名和 API 切换为 `categoryController.ts`。逐项如下：

```vue
<template>
  <div id="categoryManagePage">
    <a-form layout="inline" :model="searchParams" @finish="doSearch">
      <a-form-item label="名称">
        <a-input v-model:value="searchParams.name" placeholder="输入分类名" allow-clear />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">搜索</a-button>
          <a-button type="primary" ghost @click="openCreateModal">新增</a-button>
        </a-space>
      </a-form-item>
    </a-form>
    <div style="margin-bottom: 16px" />
    <a-table
      row-key="id"
      :columns="columns"
      :data-source="dataList"
      :pagination="pagination"
      @change="doTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'name'">
          <a-tag :color="record.color || undefined">{{ record.name }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'createTime'">
          {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a @click="openEditModal(record)">编辑</a>
            <a-popconfirm title="确认删除？" @confirm="doDelete(record.id)">
              <a-button danger type="link" size="small">删除</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal
      v-model:open="modalOpen"
      :title="editingId ? '编辑分类' : '新增分类'"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="closeModal"
      :confirm-loading="submitting"
    >
      <a-form :model="formState" layout="vertical">
        <a-form-item label="分类名" required>
          <a-input v-model:value="formState.name" placeholder="1-32 字符" :maxlength="32" allow-clear />
        </a-form-item>
        <a-form-item label="颜色（可选，十六进制）">
          <a-input v-model:value="formState.color" placeholder="例如 #1677ff，留空使用默认色" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  addCategoryUsingPost,
  deleteCategoryUsingPost,
  editCategoryUsingPost,
  listCategoryByPageUsingPost,
} from '@/api/categoryController.ts'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import type { ColumnsType } from 'ant-design-vue/es/table'

const columns: ColumnsType<API.CategoryVO> = [
  { title: 'ID', dataIndex: 'id', width: 80 },
  { title: '名称', dataIndex: 'name' },
  { title: '创建时间', dataIndex: 'createTime' },
  { title: '操作', key: 'action', width: 160 },
]

const dataList = ref<API.CategoryVO[]>([])
const total = ref(0)

const searchParams = reactive<API.CategoryQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const fetchData = async () => {
  const res = await listCategoryByPageUsingPost({ ...searchParams })
  if (res.data.code === 0 && res.data.data) {
    dataList.value = res.data.data.records ?? []
    total.value = Number(res.data.data.total ?? 0)
  } else {
    message.error('获取分类失败：' + (res.data.message || '未知错误'))
  }
}

onMounted(fetchData)

const pagination = computed(() => ({
  current: searchParams.current,
  pageSize: searchParams.pageSize,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

const doSearch = () => {
  searchParams.current = 1
  fetchData()
}

const doDelete = async (id: number) => {
  const res = await deleteCategoryUsingPost({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    fetchData()
  } else {
    message.error('删除失败：' + (res.data.message || '未知错误'))
  }
}

const modalOpen = ref(false)
const submitting = ref(false)
const editingId = ref<number | undefined>(undefined)
const formState = reactive({ name: '', color: '' })

const openCreateModal = () => {
  editingId.value = undefined
  formState.name = ''
  formState.color = ''
  modalOpen.value = true
}

const openEditModal = (record: API.CategoryVO) => {
  editingId.value = record.id
  formState.name = record.name ?? ''
  formState.color = record.color ?? ''
  modalOpen.value = true
}

const closeModal = () => { modalOpen.value = false }

const onSubmit = async () => {
  if (!formState.name || !formState.name.trim()) {
    message.warning('请输入分类名')
    return
  }
  submitting.value = true
  try {
    const api = editingId.value
      ? editCategoryUsingPost({ id: editingId.value, name: formState.name, color: formState.color })
      : addCategoryUsingPost({ name: formState.name, color: formState.color })
    const res = await api
    if (res.data.code === 0) {
      message.success(editingId.value ? '更新成功' : '创建成功')
      closeModal()
      fetchData()
    } else {
      message.error((editingId.value ? '更新失败：' : '创建失败：') + (res.data.message || '未知错误'))
    }
  } finally {
    submitting.value = false
  }
}
</script>
```

- [ ] **Step 2: 提交**

```bash
git add yu-picture-frontend/src/pages/admin/CategoryManagePage.vue
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): 新增分类管理页面 CategoryManagePage"
```

---

## Task 9: 路由注册

**Files:**
- Modify: `yu-picture-frontend/src/router/index.ts`

- [ ] **Step 1: 追加 Tag/Category ManagePage 到 import 列表**

在 index.ts 中找到并修改 import 部分：

```ts
import TagManagePage from '@/pages/admin/TagManagePage.vue'
import CategoryManagePage from '@/pages/admin/CategoryManagePage.vue'
```

- [ ] **Step 2: 在 routes 数组中追加两条**

建议放在 `/admin/spaceUserManage/:id` 后面、`/add_picture` 之前，与其他 admin 路由并排：

```ts
{
  path: '/admin/tagManage',
  name: '标签管理',
  component: TagManagePage,
},
{
  path: '/admin/categoryManage',
  name: '分类管理',
  component: CategoryManagePage,
},
```

- [ ] **Step 3: 类型校验与构建**

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```

期望：通过

- [ ] **Step 4: 提交**

```bash
git add yu-picture-frontend/src/router/index.ts
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): 注册标签管理 / 分类管理路由"
```

---

## Task 10: 端到端手动验收

**Files:**
- 无新文件（手工操作）

- [ ] **Step 1: 初始化数据库**

连接 `yu_picture` 数据库，执行 `sql/tag_category_init.sql`：

```bash
mysql -u root -p yu_picture < sql/tag_category_init.sql
```

期望：两张表创建成功，默认数据插入成功，主键从 1 开始。

- [ ] **Step 2: 启动后端**

```bash
cd yu-picture-backend && ./mvnw spring-boot:run
```

期望：日志中出现 `Started YuPictureApplication` 类名（与当前启动类一致）

- [ ] **Step 3: 启动前端**

```bash
cd yu-picture-frontend && npm run dev
```

期望：Vite 启动在 `http://localhost:5173` 之类端口

- [ ] **Step 4: 登录管理员账号，访问 `/admin/tagManage`**

检查项（全部应通过）：
- [ ] 默认 9 条标签完整显示，分页、颜色为空时回退到默认 Ant Design 样式
- [ ] "新增" 弹窗正常、新增后刷新列表
- [ ] "编辑" 改名流程正常、"名称已存在" 消息呈现
- [ ] 新建标签并在图片详情中引用它后，尝试删除该标签应看到"已被 N 张图片使用，无法删除"消息，删除失败
- [ ] 未引用的标签可删除成功

- [ ] **Step 5: 访问 `/admin/categoryManage`**

同上检查（默认 5 条、增删改、删除保护）。

- [ ] **Step 6: 验证改造后的 tag_category 接口**

```bash
curl -s http://localhost:8123/api/picture/tag_category | jq .
```

期望：返回的 tagList / categoryList 与数据库数据一致。

- [ ] **Step 7: 验证鉴权**

未登录或非管理员访问 `/api/tag/add` 应返回 HTTP 401/403（旧版 AOP 通过 NotPermissionException → GlobalExceptionHandler 转为 NO_AUTH_ERROR）。

---

## API 快速索引（Task 5 完成后参考）

| 端点 | 方法 | 鉴权 | 作用 |
|---|---|---|---|
| `/api/tag/add` | POST | admin | 新增标签 |
| `/api/tag/edit` | POST | admin | 编辑标签 |
| `/api/tag/delete` | POST | admin | 删除标签 |
| `/api/tag/list/page` | POST | admin | 分页搜索 |
| `/api/tag/list/all` | GET | 登录 | 全量列表 |
| `/api/category/add` | POST | admin | 同上 |
| `/api/category/edit` | POST | admin | 同上 |
| `/api/category/delete` | POST | admin | 同上 |
| `/api/category/list/page` | POST | admin | 同上 |
| `/api/category/list/all` | GET | 登录 | 同上 |
| `/api/picture/tag_category` | GET | 公开 | 改造后从 DB 读取 |

## 自检（Spec coverage）

| Spec 章节 | 对应 Task |
|---|---|
| §2 数据库设计 | Task 1 (SQL) |
| §3.1 Entity / Mapper | Task 2 |
| §3.6 DTO + §3.7 VO | Task 3 |
| §3.3 Service / §3.5 删除保护 | Task 4 |
| §3.2 Controller / §3.8 改造 tag_category | Task 5 |
| §4.5 前端 API 客户端 | Task 6 |
| §4.1 TagManagePage | Task 7 |
| §4.1 CategoryManagePage | Task 8 |
| §4.2 路由 | Task 9 |
| §7 验收清单 | Task 10 |

无遗漏。Task 4 引入 `TagServiceImpl` 内部注入 `PictureMapper` 代替注入 `PictureService`，是为了避免 `Service` 层在 Tag 与 Picture 之间形成双向依赖——这符合 spec §3.5 的设计，同时保持代码可行性；spec 未明确要求注入方向，这种调整是合理实现细节。

## 执行交接

计划已保存到 `docs/superpowers/plans/2026-07-05-tag-category-management.md`。两条路径：

1. **Subagent 驱动（推荐）** — 每 Task 派发一个子代理，Task 间 review；适合想完全放手让法典自动跑
2. **内联执行** — 在主会话中用 `executing-plans` 按批次推进，关键 Task 后人工确认

你倾向哪种？
