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

