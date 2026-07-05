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

