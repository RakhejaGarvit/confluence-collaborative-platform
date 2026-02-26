-- Migration: Add page ownership, last edited metadata, and page_access table.
-- Run: mysql -u root -p confluence_db < database/migration-owner-and-access.sql
-- If a step fails (e.g. column already exists), skip that step and run the rest.

USE confluence_db;

-- 1. Add owner_id (copy from created_by for existing rows)
ALTER TABLE pages ADD COLUMN owner_id BIGINT NULL AFTER parent_id;
UPDATE pages SET owner_id = created_by WHERE owner_id IS NULL;
ALTER TABLE pages MODIFY owner_id BIGINT NOT NULL;
ALTER TABLE pages ADD CONSTRAINT fk_pages_owner FOREIGN KEY (owner_id) REFERENCES users(id);

-- 2. Add last_edited_by, last_edited_at
ALTER TABLE pages ADD COLUMN last_edited_by BIGINT NULL AFTER updated_by;
ALTER TABLE pages ADD COLUMN last_edited_at TIMESTAMP NULL AFTER last_edited_by;
ALTER TABLE pages ADD CONSTRAINT fk_pages_last_edited FOREIGN KEY (last_edited_by) REFERENCES users(id) ON DELETE SET NULL;

-- 3. Create page_access table
CREATE TABLE IF NOT EXISTS page_access (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    page_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    permission ENUM('VIEW', 'EDIT') NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (page_id) REFERENCES pages(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_page_user (page_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
