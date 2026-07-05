# Task 1 brief: SQL migration - add `use_count` columns

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 1

**Goal:** Create `sql/migrate_20260705_use_count.sql` that adds `use_count BIGINT NOT NULL DEFAULT 0` to both `tag` and `category` tables.

**Files:**
- Create: `sql/migrate_20260705_use_count.sql`

**Constraints:**
- Pure SQL DDL file. No backend code in this task.
- Use `ALTER TABLE ... ADD COLUMN` (not recreate table). Existing data must survive.
- Column: `use_count BIGINT NOT NULL DEFAULT 0` with a COMMENT.
- Filename must be `migrate_20260705_use_count.sql`.

**Verification:**
- Apply to local MySQL: `mysql -u root -p yupicture < sql/migrate_20260705_use_count.sql`
- Verify: `DESCRIBE tag; DESCRIBE category;` shows `use_count` row.

**Commit message convention:** `feat(sql): add use_count columns to tag/category`
