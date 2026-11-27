-- ============================================================
-- 建表迁移脚本（M4 表结构建议 T-M4-04 落盘稿）
-- 版本号：v0.1.0-SNAPSHOT
-- 编号说明：V20261127001，由框架/数据负责人统一分配，仅新增文件，不修改历史脚本
-- 设计依据：doc/06-数据库设计/01-数据库设计说明书.md §1/§4/§5/§7；api.yaml
-- 数据库：MySQL 8.0，utf8mb4；主键统一 BIGINT 自增（system_config 除外）
-- 外键：全部逻辑外键，DDL 不加 FOREIGN KEY（已定稿）
-- 会话状态 ACTIVE/IDLE/ARCHIVED 仅前端逻辑，conversation 无 status 字段
-- ============================================================

-- 1. kb_document 知识库文档元信息（M1）
CREATE TABLE `kb_document` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
  `category` VARCHAR(20) DEFAULT NULL COMMENT '文档分类：景区介绍/游览路线/历史文化/服务设施/常见问题（api.yaml DocumentCategory）',
  `file_name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
  `file_type` VARCHAR(16) NOT NULL COMMENT '文件类型：txt/md/pdf',
  `status` VARCHAR(20) NOT NULL COMMENT '解析状态：PENDING/READY/FAILED',
  `uploader_id` BIGINT DEFAULT NULL COMMENT '上传管理员 ID（逻辑外键 admin_user.id）',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_document_category` (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档元信息';

-- 2. kb_chunk 文档切片与检索索引（M1）
CREATE TABLE `kb_chunk` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `document_id` BIGINT NOT NULL COMMENT '所属文档 ID（逻辑外键 kb_document.id）',
  `chunk_index` INT NOT NULL COMMENT '切片序号',
  `content` TEXT NOT NULL COMMENT '切片正文，不超过 500 字',
  `source` VARCHAR(255) NOT NULL COMMENT '来源标注信息，回答时展示',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_chunk_document_id` (`document_id`),
  FULLTEXT KEY `ft_kb_chunk_content` (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档切片与检索索引';

-- 3. faq 常见问题（M1）
CREATE TABLE `faq` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question` VARCHAR(500) NOT NULL COMMENT '问题',
  `answer` TEXT NOT NULL COMMENT '答案',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用，0 停用',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='常见问题，命中后直接返回';

-- 4. conversation 会话（M4）—— 无 status 字段，会话状态不落库
CREATE TABLE `conversation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `visitor_ref` VARCHAR(64) DEFAULT NULL COMMENT '已登录游客账号标识（逻辑关联 visitor_user.username），非真实个人信息',
  `title` VARCHAR(200) DEFAULT NULL COMMENT '会话标题，可取首条问题摘要',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_conversation_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话记录，状态仅前端逻辑';

-- 5. message 会话消息（M4）
CREATE TABLE `message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `conversation_id` BIGINT NOT NULL COMMENT '所属会话 ID（逻辑外键 conversation.id）',
  `role` VARCHAR(16) NOT NULL COMMENT '发送方角色：VISITOR/ASSISTANT',
  `content` TEXT NOT NULL COMMENT '消息正文',
  `sources` TEXT DEFAULT NULL COMMENT 'SourceRef 数组 JSON 文本；仅 ASSISTANT 有值，无命中为 []，VISITOR 为 NULL',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_message_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话消息，含来源标注';

-- 6. feedback 满意度评价（M4）
CREATE TABLE `feedback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `conversation_id` BIGINT NOT NULL COMMENT '所属会话 ID（逻辑外键 conversation.id）',
  `rating` TINYINT NOT NULL COMMENT '满意度评分，1~5 整数（5 级量表）',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_feedback_conversation_id` (`conversation_id`),
  KEY `idx_feedback_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客满意度评价';

-- 7. route 游览路线主信息（M3）
CREATE TABLE `route` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(200) NOT NULL COMMENT '路线名称',
  `description` TEXT DEFAULT NULL COMMENT '路线简介',
  `tags` VARCHAR(255) DEFAULT NULL COMMENT '兴趣标签，英文逗号分隔字符串，按单个标签精确匹配，不建索引',
  `status` VARCHAR(20) NOT NULL COMMENT '路线状态：ENABLED/DISABLED',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游览路线主信息';

-- 8. route_spot 路线站点（M3）
CREATE TABLE `route_spot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `route_id` BIGINT NOT NULL COMMENT '所属路线 ID（逻辑外键 route.id）',
  `spot_name` VARCHAR(200) NOT NULL COMMENT '站点名称',
  `sort_order` INT NOT NULL COMMENT '游览顺序',
  `highlight` TEXT DEFAULT NULL COMMENT '讲解重点',
  `source_ref` VARCHAR(255) DEFAULT NULL COMMENT '关联知识来源，格式 kb_chunk:<id>',
  PRIMARY KEY (`id`),
  KEY `idx_route_spot_route_id` (`route_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='路线站点与讲解重点';

-- 9. visitor_user 游客账号（M5）
CREATE TABLE `visitor_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(64) NOT NULL COMMENT '游客登录账号（模拟数据）',
  `password_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt 加密后的密码，禁止明文',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用，0 停用',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_visitor_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客账号，支撑登录与会话归属';

-- 10. admin_user 管理员账号（M5）
CREATE TABLE `admin_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号（模拟数据）',
  `password_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt 加密后的密码，禁止明文',
  `role` VARCHAR(32) NOT NULL COMMENT '角色标识：ADMIN/OPERATOR',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用，0 停用',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员账号与角色';

-- 11. document_permission 文档权限规则（M5）
CREATE TABLE `document_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `document_id` BIGINT NOT NULL COMMENT '文档 ID（逻辑外键 kb_document.id）',
  `role` VARCHAR(32) NOT NULL COMMENT '角色标识',
  `permission` VARCHAR(32) NOT NULL COMMENT '权限类型：VIEW/EDIT（api.yaml）',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_document_permission_document_id` (`document_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档权限规则';

-- 12. system_config 系统配置（M5）—— 主键为 config_key，非自增 id
CREATE TABLE `system_config` (
  `config_key` VARCHAR(100) NOT NULL COMMENT '配置键，如 welcome_message',
  `config_value` TEXT NOT NULL COMMENT '配置值',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置（欢迎语等）';
