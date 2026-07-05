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

