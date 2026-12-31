-- =============================================================================
-- Migration 007: Follows, notification preferences, groups and events
-- Adds 6 tables and 2 columns (notifications.detail, posts.group_id). Nothing is removed or renamed, and existing data
-- stays as it is: the new columns are empty (NULL), and the notification types a
-- member had turned off in user_settings (migration 006) are copied, so nobody
-- starts getting notifications they had turned off. The old notify_* columns of
-- user_settings stay but are no longer read.
--
-- Run ONCE, after migrations 001 to 006, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/007_community.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- Follow: one member sees another member's posts without being connected.
-- Separate from connections: following needs no acceptance and goes one way.
CREATE TABLE member_follows (
    follower_id  INT        NOT NULL,
    followee_id  INT        NOT NULL,
    created_at   TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (follower_id, followee_id),
    KEY idx_member_follows_followee (followee_id),

    CONSTRAINT fk_member_follows_follower
        FOREIGN KEY (follower_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_member_follows_followee
        FOREIGN KEY (followee_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT chk_member_follows_self
        CHECK (follower_id <> followee_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Settings > Notifications: one row per member and notification type that the
-- member changed. No row: shown in SiraHub (in_app) and not emailed.
--   type   like, comment, repost, mention, invite, connected, follow, milestone,
--          message, group_request, group_accepted, group_post, event_attend,
--          event_cancelled, company_job, profile_view, jobs
CREATE TABLE notification_settings (
    user_id  INT          NOT NULL,
    type     VARCHAR(30)  NOT NULL,
    in_app   TINYINT(1)   NOT NULL DEFAULT 1,
    email    TINYINT(1)   NOT NULL DEFAULT 0,

    PRIMARY KEY (user_id, type),

    CONSTRAINT fk_notification_settings_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- What members had turned off on the earlier Notifications settings page.
INSERT INTO notification_settings (user_id, type, in_app)
    SELECT user_id, 'like', 0 FROM user_settings WHERE notify_likes = 0
    UNION ALL SELECT user_id, 'comment', 0 FROM user_settings WHERE notify_comments = 0
    UNION ALL SELECT user_id, 'repost', 0 FROM user_settings WHERE notify_reposts = 0
    UNION ALL SELECT user_id, 'message', 0 FROM user_settings WHERE notify_messages = 0
    UNION ALL SELECT user_id, 'invite', 0 FROM user_settings WHERE notify_network = 0
    UNION ALL SELECT user_id, 'connected', 0 FROM user_settings WHERE notify_network = 0;

-- A second detail of a notification, shown with the member's name: the name of
-- the group or event, the company, or the new position.
ALTER TABLE notifications
    ADD COLUMN detail VARCHAR(200) NULL AFTER message;

-- Groups. Public: anyone joins at once and reads the posts. Private: members
-- ask to join and an owner or admin of the group accepts; only members read the posts.
CREATE TABLE member_groups (
    group_id     INT                          NOT NULL AUTO_INCREMENT,
    owner_id     INT                          NOT NULL,
    name         VARCHAR(100)                 NOT NULL,
    description  TEXT                         NOT NULL,
    rules        TEXT                         NULL,
    privacy      ENUM('Public', 'Private')    NOT NULL DEFAULT 'Public',
    created_at   TIMESTAMP                    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (group_id),
    KEY idx_member_groups_owner (owner_id),
    KEY idx_member_groups_name (name),

    CONSTRAINT fk_member_groups_owner
        FOREIGN KEY (owner_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Members of a group and requests to join it.
--   role    Owner (one per group), Admin (accepts requests, removes posts and members), Member
--   status  Requested (waits for an owner or admin) or Member
CREATE TABLE group_members (
    group_id      INT                                NOT NULL,
    user_id       INT                                NOT NULL,
    role          ENUM('Owner', 'Admin', 'Member')   NOT NULL DEFAULT 'Member',
    status        ENUM('Requested', 'Member')        NOT NULL,
    requested_at  TIMESTAMP                          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    joined_at     TIMESTAMP                          NULL,

    PRIMARY KEY (group_id, user_id),
    KEY idx_group_members_user (user_id, status),

    CONSTRAINT fk_group_members_group
        FOREIGN KEY (group_id) REFERENCES member_groups (group_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_group_members_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A post in a group's discussion. Group posts are not in the feed and cannot be reposted.
ALTER TABLE posts
    ADD COLUMN group_id INT NULL AFTER repost_of,
    ADD KEY idx_posts_group (group_id, created_at),
    ADD CONSTRAINT fk_posts_group
        FOREIGN KEY (group_id) REFERENCES member_groups (group_id)
        ON DELETE CASCADE ON UPDATE RESTRICT;

-- Events that members organise. Online events have a link, events in person a place.
-- cancelled_at: the organiser cancelled it; it stays visible as cancelled.
CREATE TABLE events (
    event_id      INT                            NOT NULL AUTO_INCREMENT,
    organizer_id  INT                            NOT NULL,
    title         VARCHAR(150)                   NOT NULL,
    description   TEXT                           NOT NULL,
    format        ENUM('Online', 'In person')    NOT NULL,
    location      VARCHAR(200)                   NULL,
    online_link   VARCHAR(255)                   NULL,
    starts_at     DATETIME                       NOT NULL,
    ends_at       DATETIME                       NULL,
    banner_path   VARCHAR(64)                    NULL,
    cancelled_at  DATETIME                       NULL,
    created_at    TIMESTAMP                      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (event_id),
    KEY idx_events_starts (starts_at),
    KEY idx_events_organizer (organizer_id),

    CONSTRAINT fk_events_organizer
        FOREIGN KEY (organizer_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_events_place
        CHECK ((format = 'Online' AND online_link IS NOT NULL) OR (format = 'In person' AND location IS NOT NULL)),
    CONSTRAINT chk_events_end
        CHECK (ends_at IS NULL OR ends_at > starts_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Who is interested in an event, or attends it.
CREATE TABLE event_attendees (
    event_id    INT                                NOT NULL,
    user_id     INT                                NOT NULL,
    response    ENUM('Interested', 'Attending')    NOT NULL,
    created_at  TIMESTAMP                          NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (event_id, user_id),
    KEY idx_event_attendees_user (user_id),

    CONSTRAINT fk_event_attendees_event
        FOREIGN KEY (event_id) REFERENCES events (event_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_event_attendees_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
