-- =============================================================================
-- Migration 005: post reactions, chat attachments and richer notifications
-- Adds 2 tables (post_likes, post_comments), 1 column to posts, 4 columns to
-- messages and 2 columns to notifications. Nothing is removed or renamed, and
-- existing data stays as it is: every new column is empty (NULL).
-- Chat attachments are stored as files in the folder "messages" inside the
-- private upload folder (upload.dir), not in the database.
--
-- Run ONCE, after migrations 001 to 004, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/005_social_messaging.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- A repost is a post of its own whose repost_of names the original post. It has
-- no text or file; deleting the original deletes its reposts. A member reposts
-- a post only once.
ALTER TABLE posts
    ADD COLUMN repost_of  INT  NULL AFTER media_path,
    ADD UNIQUE KEY uq_posts_repost (user_id, repost_of),
    ADD KEY idx_posts_repost_of (repost_of),
    ADD CONSTRAINT fk_posts_repost_of
        FOREIGN KEY (repost_of) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT;

-- One like of a member for a post. Unlike deletes the row.
CREATE TABLE post_likes (
    post_id     INT        NOT NULL,
    user_id     INT        NOT NULL,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),
    KEY idx_post_likes_user (user_id),

    CONSTRAINT fk_post_likes_post
        FOREIGN KEY (post_id) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_likes_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A comment on a post, or a reply to a comment (parent_id). Replies are one
-- level deep: a reply to a reply belongs to the same first comment. Deleting a
-- post or a comment deletes its replies.
CREATE TABLE post_comments (
    comment_id  INT        NOT NULL AUTO_INCREMENT,
    post_id     INT        NOT NULL,
    user_id     INT        NOT NULL,
    parent_id   INT        NULL,
    body        TEXT       NOT NULL,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (comment_id),
    KEY idx_post_comments_post (post_id, comment_id),
    KEY idx_post_comments_parent (parent_id),

    CONSTRAINT fk_post_comments_post
        FOREIGN KEY (post_id) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_comments_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_comments_parent
        FOREIGN KEY (parent_id) REFERENCES post_comments (comment_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A file or picture sent in a chat. attachment_path is the random name of the
-- stored file, attachment_name the name the sender's file had. A message with an
-- attachment may have empty text.
ALTER TABLE messages
    ADD COLUMN attachment_path  VARCHAR(64)              NULL AFTER body,
    ADD COLUMN attachment_name  VARCHAR(150)             NULL AFTER attachment_path,
    ADD COLUMN attachment_type  ENUM('Image', 'File')    NULL AFTER attachment_name,
    ADD COLUMN attachment_size  INT                      NULL AFTER attachment_type,
    ADD CONSTRAINT chk_messages_attachment
        CHECK ((attachment_path IS NULL) = (attachment_type IS NULL)
           AND (attachment_path IS NULL) = (attachment_name IS NULL)
           AND (attachment_path IS NULL) = (attachment_size IS NULL));

-- actor_id: the member whose action the notification is about (who liked,
-- commented, wrote ...), so the list can show their photo. NULL for older
-- notifications and for news from the system.
-- hidden_at: the owner deleted the notification from their list. The row stays,
-- because the Employer's vacancy page reads a rejection reason from it.
ALTER TABLE notifications
    ADD COLUMN actor_id   INT        NULL AFTER user_id,
    ADD COLUMN hidden_at  TIMESTAMP  NULL AFTER is_read,
    ADD KEY idx_notifications_actor (actor_id),
    ADD CONSTRAINT fk_notifications_actor
        FOREIGN KEY (actor_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE RESTRICT;
