# Task 1 Report

## Status: DONE

## Files Created / Committed
- `sql/tag_category_init.sql` — DB schema for `tag` and `category` tables plus default seed data

## Commit
- `22b37a5` — `feat(sql): 添加 tag / category 表与初始化数据`

## Self-Review
- DDL matches brief verbatim: `IF NOT EXISTS`, `AUTO_INCREMENT` PK, same columns/constraints on both tables (VARCHAR(64) name with UNIQUE key, color with default `#1677ff`, createTime/updateTime/isDelete), `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`.
- Seed data exactly matches the brief: 9 tag rows (`热门,搞笑,生活,高清,艺术,校园,背景,简历,创意`) and 5 category rows (`模板,电商,表情包,素材,海报`).
- Idempotent design — `CREATE TABLE IF NOT EXISTS` means re-runs won't break; the only caveat is that re-running could duplicate seed rows (no `IGNORE` / `ON DUPLICATE KEY`), which is fine per the brief but worth flagging to DB admins.
- No application code executed or affected.
