-- ============================================
-- Conversation Service Database Schema
-- ============================================

-- Conversation table
CREATE TABLE IF NOT EXISTS conversation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Conversation ID',
    user_id BIGINT NOT NULL COMMENT 'User ID',
    kb_id BIGINT DEFAULT NULL COMMENT 'Default Knowledge Base ID',
    title VARCHAR(255) DEFAULT NULL COMMENT 'Conversation Title',
    last_message VARCHAR(500) DEFAULT NULL COMMENT 'Last Message Summary',
    message_count INT NOT NULL DEFAULT 0 COMMENT 'Message Count',
    status TINYINT NOT NULL DEFAULT 1 COMMENT 'Status: 1-Active 0-Deleted 2-Archived',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create Time',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update Time',
    INDEX idx_user_id (user_id),
    INDEX idx_kb_id (kb_id),
    INDEX idx_status (status),
    INDEX idx_user_status_time (user_id, status, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Conversation Table';

-- Message table
CREATE TABLE IF NOT EXISTS message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Message ID',
    conversation_id BIGINT NOT NULL COMMENT 'Conversation ID',
    role VARCHAR(20) NOT NULL COMMENT 'Role: user/assistant/system',
    content LONGTEXT NOT NULL COMMENT 'Message Content',
    sequence_no INT NOT NULL COMMENT 'Message Sequence Number',
    token_count INT DEFAULT NULL COMMENT 'Token Count (optional)',
    status TINYINT NOT NULL DEFAULT 1 COMMENT 'Status: 1-Active 0-Deleted',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create Time',
    INDEX idx_conversation_id (conversation_id),
    INDEX idx_conversation_seq (conversation_id, sequence_no),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Message Table';
