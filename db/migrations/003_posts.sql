-- =============================================================================
-- Migration 003: posts (dashboard updates and articles)
-- Adds 1 table: posts. Nothing is removed or changed, and existing data stays
-- as it is. Photos and videos are stored as files in the folder "posts" inside
-- the private upload folder (upload.dir), not in the database.
--
-- Run ONCE, after migrations 001 and 002, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/003_posts.sql
-- A new database created with the current schema.sql already has this table.
-- =============================================================================

SET NAMES utf8mb4;

-- An update or article that a member shares with their connections. An update
-- has text, a photo or a video (or text with one of them); an article always has
-- a title. media_path is the random name of the stored file, outside the web
-- folder. Only the author and the author's connections can read a post.
CREATE TABLE posts (
    post_id     INT                        NOT NULL AUTO_INCREMENT,
    user_id     INT                        NOT NULL,
    kind        ENUM('Update', 'Article')  NOT NULL DEFAULT 'Update',
    title       VARCHAR(150)               NULL,
    body        TEXT                       NOT NULL,
    media_type  ENUM('Photo', 'Video')     NULL,
    media_path  VARCHAR(64)                NULL,
    created_at  TIMESTAMP                  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id),
    KEY idx_posts_user (user_id, created_at),

    CONSTRAINT fk_posts_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT chk_posts_media
        CHECK ((media_type IS NULL) = (media_path IS NULL)),
    CONSTRAINT chk_posts_article
        CHECK (kind = 'Update' OR title IS NOT NULL)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
