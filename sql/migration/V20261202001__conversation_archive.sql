-- 会话归档标记：游客端「历史对话」支持归档分组（M2 会话管理）
-- 与 backend/src/main/resources/db/migration/V3__conversation_archive.sql 保持一致
ALTER TABLE `conversation`
    ADD COLUMN `archived` TINYINT NOT NULL DEFAULT 0 COMMENT '是否归档：0 未归档 / 1 已归档' AFTER `title`;
