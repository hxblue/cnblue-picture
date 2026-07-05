-- ===========================================================================
-- Migration: rename use_count -> useCount (match project's camelCase column convention)
-- Date: 2026-07-05
-- Note: project sets map-underscore-to-camel-case=false, so all columns are camelCase.
--       Initial sprint shipped a migration that created the column as snake_case
--       (use_count); this migration renames it to the correct camelCase (useCount).
-- ===========================================================================
ALTER TABLE `tag`     CHANGE COLUMN `use_count` `useCount` BIGINT NOT NULL DEFAULT 0 COMMENT '使用次数（定时任务刷新）';
ALTER TABLE `category` CHANGE COLUMN `use_count` `useCount` BIGINT NOT NULL DEFAULT 0 COMMENT '使用次数（定时任务刷新）';
