-- =============================================================================
-- Migration 002: network and messages (Phase 2)
-- Adds 2 tables: connections and messages. Nothing is removed or changed, and
-- existing data stays as it is. Notifications use the existing table.
--
-- Run ONCE, after migration 001, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/002_network_messages.sql
-- A new database created with the current schema.sql already has these tables.
-- =============================================================================

SET NAMES utf8mb4;

-- One connection between two members. A request is Pending until the other
-- member accepts it. Declining, withdrawing or removing deletes the row, so the
-- two can connect again later. Only one row may exist for a pair, whoever asked.
CREATE TABLE connections (
    connection_id  INT                          NOT NULL AUTO_INCREMENT,
    requester_id   INT                          NOT NULL,
    addressee_id   INT                          NOT NULL,
    status         ENUM('Pending', 'Accepted')  NOT NULL DEFAULT 'Pending',
    created_at     TIMESTAMP                    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at    TIMESTAMP                    NULL,

    PRIMARY KEY (connection_id),
    UNIQUE KEY uq_connections_pair ((LEAST(requester_id, addressee_id)), (GREATEST(requester_id, addressee_id))),
    KEY idx_connections_addressee (addressee_id, status),
    KEY idx_connections_requester (requester_id, status),

    CONSTRAINT fk_connections_requester
        FOREIGN KEY (requester_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_connections_addressee
        FOREIGN KEY (addressee_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A private message between two connected members. read_at is set when the
-- recipient opens the conversation.
CREATE TABLE messages (
    message_id    INT        NOT NULL AUTO_INCREMENT,
    sender_id     INT        NOT NULL,
    recipient_id  INT        NOT NULL,
    body          TEXT       NOT NULL,
    created_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at       TIMESTAMP  NULL,

    PRIMARY KEY (message_id),
    KEY idx_messages_recipient_read (recipient_id, read_at),
    KEY idx_messages_pair (sender_id, recipient_id, message_id),

    CONSTRAINT fk_messages_sender
        FOREIGN KEY (sender_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_messages_recipient
        FOREIGN KEY (recipient_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
