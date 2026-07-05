-- =================================================================--
-- Migration: add usage-count columns (denormalized, refreshed by scheduler)
-- Date: 2026-07-05
-- =================================================================--
ALTER TABLE `tag`
  ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT 'usage count (refreshed by scheduler)';
ALTER TABLE `category`
  ADD COLUMN `use_count` BIGINT NOT NULL DEFAULT 0 COMMENT 'usage count (refreshed by scheduler)';
