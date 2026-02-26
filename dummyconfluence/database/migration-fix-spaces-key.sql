-- Fix "Unknown column 's1_0.key'" error.
-- Safe to run multiple times (idempotent).
-- Run: mysql -u root -p confluence_db < database/migration-fix-spaces-key.sql

USE confluence_db;

-- Step 1: Add space_key only if it doesn't exist
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'spaces' AND COLUMN_NAME = 'space_key'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE spaces ADD COLUMN space_key VARCHAR(50) NULL AFTER name',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Step 2: Fill space_key for existing rows
UPDATE spaces SET space_key = CONCAT('SPACE', id) WHERE space_key IS NULL;

-- Step 3: Make NOT NULL and UNIQUE
ALTER TABLE spaces MODIFY space_key VARCHAR(50) UNIQUE NOT NULL;
