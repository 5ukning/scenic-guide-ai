-- ============================================================
-- 模拟数据种子脚本（12 张表共 62 条）
-- 版本号：v0.1.0-SNAPSHOT
-- 配套迁移：V20261127001__create_all_tables.sql
-- 设计依据：doc/06-数据库设计/01-数据库设计说明书.md §6
-- 期末作业清单：建表 SQL 及模拟数据（可一键执行）
-- 数据全部自造，无真实个人信息；密码为占位哈希，部署前替换
-- 时间统一 2026-11-18 至 2026-11-22（与 doc/06-数据库设计/02-模拟数据.md §1 口径一致）
-- 外键为逻辑外键，无物理约束；INSERT 按父表→子表顺序编排
-- ============================================================

-- 9. visitor_user（2 条，密码均为模拟值 123456 的 BCrypt 哈希）
INSERT INTO `visitor_user` (`id`,`username`,`password_hash`,`enabled`,`created_at`) VALUES
(1,'visitor01','$2b$10$QHRQdOCXWtj2GXSGMAaaueU7thHqjMYdvfuiezDUbcdShXv8Yysm6',1,'2026-11-18 09:00:00'),
(2,'visitor02','$2b$10$o1wjQY/7/ICHeF9iRKUIRukkn.5ey1aJKnI3xvIFkTuKTL.3lAdFu',1,'2026-11-18 09:00:00');

-- 10. admin_user（2 条，密码均为模拟值 123456 的 BCrypt 哈希；admin 对齐 README 演示账号）
INSERT INTO `admin_user` (`id`,`username`,`password_hash`,`role`,`enabled`,`created_at`) VALUES
(1,'admin','$2b$10$ReLln6XwGGlwyi5scr/iiusRaN5jpOKkfEoXqLsF9VTk/d7qGwdiO','ADMIN',1,'2026-11-18 09:00:00'),
(2,'operator01','$2b$10$kpNXvSmgj1Uei2Rc5HlbweHeVbRme0k7C4mN.QT3LSp8l/L9oyRsC','OPERATOR',1,'2026-11-18 09:00:00');

-- 12. system_config（2 条）
INSERT INTO `system_config` (`config_key`,`config_value`,`updated_at`) VALUES
('welcome_message','您好，欢迎来到青岚山景区智能导览，请问有什么可以帮您？','2026-11-18 09:00:00'),
('no_match_message','知识库中没有相关内容','2026-11-18 09:00:00');

-- 1. kb_document（5 条，覆盖 txt/md/pdf 与全部 5 个分类）
INSERT INTO `kb_document` (`id`,`title`,`category`,`file_name`,`file_type`,`status`,`uploader_id`,`created_at`,`updated_at`) VALUES
(1,'青岚山景区概览','景区介绍','qinglan-overview.txt','txt','READY',1,'2026-11-18 10:00:00','2026-11-18 10:05:00'),
(2,'游览路线指南','游览路线','tour-routes.md','md','READY',1,'2026-11-18 10:10:00','2026-11-18 10:15:00'),
(3,'古城墙与文庙史话','历史文化','wall-and-temple.pdf','pdf','READY',2,'2026-11-18 10:20:00','2026-11-18 10:25:00'),
(4,'游客服务中心手册','服务设施','service-center.txt','txt','READY',2,'2026-11-18 10:30:00','2026-11-18 10:35:00'),
(5,'常见咨询问答汇编','常见问题','consultation-faq.md','md','READY',1,'2026-11-18 10:40:00','2026-11-18 10:45:00');

-- 2. kb_chunk（12 条，每篇 2~4 片；id=7 供 message.sources 与 route_spot.source_ref 引用）
INSERT INTO `kb_chunk` (`id`,`document_id`,`chunk_index`,`content`,`source`,`created_at`) VALUES
(1,1,0,'青岚山景区位于城南，占地约 3 平方公里，湖畔步道全长 2 公里，适合散步与摄影。','景区概览','2026-11-18 11:00:00'),
(2,1,1,'湖畔观景台位于步道中段，可俯瞰整个湖面，是摄影推荐点位。','景区概览','2026-11-18 11:00:00'),
(3,1,2,'景区全年开放，建议游览时长 3 至 4 小时。','景区概览','2026-11-18 11:00:00'),
(4,2,0,'景区提供三条推荐路线：亲子轻松游、历史人文游、自然风光游。','路线总览','2026-11-18 11:05:00'),
(5,2,1,'历史人文游从古城墙出发，终点为文庙，全程约 1.5 小时。','历史人文路线','2026-11-18 11:05:00'),
(6,2,2,'自然风光游沿湖畔步道行进，可在观景台停留拍照。','自然风光路线','2026-11-18 11:05:00'),
(7,2,3,'亲子路线建议从东门进入，先游览湖畔步道，再参观自然博物馆，全程约 2 小时。亲子路线全程约 2 小时。','亲子路线章节','2026-11-18 11:05:00'),
(8,2,4,'自然博物馆位于湖畔步道终点，馆藏以地方自然生态标本为主，适合亲子科普。','亲子路线章节','2026-11-18 11:05:00'),
(9,3,0,'古城墙始建于明代，现存墙体约 1.2 公里，是景区核心历史遗迹。','历史文化','2026-11-18 11:10:00'),
(10,3,1,'文庙始建于清乾隆年间，大成殿保留完整木构，为省级文物保护单位。','历史文化','2026-11-18 11:10:00'),
(11,4,0,'游客服务中心位于东门内侧，提供咨询、寄存、轮椅租借与医疗服务。','服务设施','2026-11-18 11:15:00'),
(12,5,0,'门票成人 60 元，学生半价，1.2 米以下儿童免票；具体以现场公告为准。','常见问答','2026-11-18 11:20:00');

-- 3. faq（10 条，自造问答，待与 M2 的 10 个标准问题集核对）
INSERT INTO `faq` (`id`,`question`,`answer`,`enabled`,`created_at`,`updated_at`) VALUES
(1,'景区每天几点开放？','景区每日 08:30—17:00 开放，节假日延长至 18:00。',1,'2026-11-19 09:00:00','2026-11-19 09:00:00'),
(2,'门票多少钱？','成人票 60 元，学生半价，1.2 米以下儿童免票。',1,'2026-11-19 09:01:00','2026-11-19 09:01:00'),
(3,'门票需要提前预约吗？','旺季建议提前一天在官方渠道预约购票，淡季可现场购票。',1,'2026-11-19 09:02:00','2026-11-19 09:02:00'),
(4,'景区有停车场吗？','景区共设 3 处停车场，东门停车场车位最多。',1,'2026-11-19 09:03:00','2026-11-19 09:03:00'),
(5,'可以携带宠物入园吗？','除导盲犬外，其他宠物谢绝入园。',1,'2026-11-19 09:04:00','2026-11-19 09:04:00'),
(6,'游客服务中心在哪里？','游客服务中心位于东门内侧，提供咨询、寄存与轮椅租借。',1,'2026-11-19 09:05:00','2026-11-19 09:05:00'),
(7,'景区有讲解服务吗？','可在游客服务中心租借电子讲解器，也可跟随志愿者讲解场次。',1,'2026-11-19 09:06:00','2026-11-19 09:06:00'),
(8,'亲子路线需要多长时间？','亲子路线全程约 2 小时，适合带儿童的家庭。',1,'2026-11-19 09:07:00','2026-11-19 09:07:00'),
(9,'文庙的开放时间？','文庙每日 09:00—16:30 开放，周一例行维护。',1,'2026-11-19 09:08:00','2026-11-19 09:08:00'),
(10,'景区有哪些历史文化景点？','主要历史文化景点包括古城墙与文庙。',1,'2026-11-19 09:09:00','2026-11-19 09:09:00');

-- 7. route（4 条）
INSERT INTO `route` (`id`,`name`,`description`,`tags`,`status`,`created_at`,`updated_at`) VALUES
(1,'亲子轻松游','适合家庭带儿童游览，节奏舒缓。','亲子,科普','ENABLED','2026-11-19 14:00:00','2026-11-19 14:05:00'),
(2,'历史人文游','串联古城墙与文庙，了解景区历史。','历史,文化','ENABLED','2026-11-19 14:10:00','2026-11-19 14:15:00'),
(3,'自然风光游','沿湖畔步道欣赏自然景色。','自然风光,摄影','ENABLED','2026-11-19 14:20:00','2026-11-19 14:25:00'),
(4,'夜游古城','夜间灯光与文庙广场活动。','夜游,文化','ENABLED','2026-11-19 14:30:00','2026-11-19 14:35:00');

-- 8. route_spot（8 条，每条路线 2 站，按 sort_order 排序）
INSERT INTO `route_spot` (`id`,`route_id`,`spot_name`,`sort_order`,`highlight`,`source_ref`,`created_at`) VALUES
(1,1,'东门入口',1,'集合与购票，领取导览图。','kb_chunk:7','2026-11-19 15:00:00'),
(2,1,'自然博物馆',2,'地方自然生态标本，适合亲子科普。','kb_chunk:8','2026-11-19 15:00:00'),
(3,2,'古城墙',1,'明代城墙，现存约 1.2 公里。','kb_chunk:9','2026-11-19 15:05:00'),
(4,2,'文庙',2,'清代木构大成殿，省级文保单位。','kb_chunk:10','2026-11-19 15:05:00'),
(5,3,'湖畔步道',1,'全长 2 公里，适合散步与摄影。','kb_chunk:1','2026-11-19 15:10:00'),
(6,3,'观景台',2,'俯瞰湖面，摄影推荐点位。','kb_chunk:2','2026-11-19 15:10:00'),
(7,4,'文庙广场',1,'夜间灯光与广场活动。','kb_chunk:10','2026-11-19 15:15:00'),
(8,4,'古城墙灯光带',2,'夜间灯光展示，适合夜游拍照。','kb_chunk:9','2026-11-19 15:15:00');

-- 11. document_permission（3 条）
INSERT INTO `document_permission` (`id`,`document_id`,`role`,`permission`,`created_at`) VALUES
(1,1,'ADMIN','EDIT','2026-11-20 08:00:00'),
(2,2,'OPERATOR','VIEW','2026-11-20 08:05:00'),
(3,3,'ADMIN','VIEW','2026-11-20 08:10:00');

-- 4. conversation（3 条，会话状态不落库，无 status 字段）
INSERT INTO `conversation` (`id`,`visitor_ref`,`title`,`created_at`,`updated_at`) VALUES
(1,'visitor01','景区开放时间咨询','2026-11-20 09:15:00','2026-11-20 09:15:12'),
(2,'visitor02','亲子游览路线推荐','2026-11-21 14:02:00','2026-11-21 14:04:10'),
(3,'visitor01','历史文化景点讲解','2026-11-22 10:30:00','2026-11-22 10:30:22');

-- 5. message（8 条；ASSISTANT 的 sources 为 SourceRef JSON 数组文本，FAQ 命中时 chunkId/documentTitle 为 null）
INSERT INTO `message` (`id`,`conversation_id`,`role`,`content`,`sources`,`created_at`) VALUES
(1,1,'VISITOR','景区每天几点开放？',NULL,'2026-11-20 09:15:00'),
(2,1,'ASSISTANT','景区每日 08:30—17:00 开放，节假日延长至 18:00。','[{"chunkId":null,"documentTitle":null,"source":"景区每天几点开放？","snippet":"景区每日 08:30—17:00 开放，节假日延长至 18:00。"}]','2026-11-20 09:15:12'),
(3,2,'VISITOR','想带孩子玩，有什么路线推荐？',NULL,'2026-11-21 14:02:00'),
(4,2,'ASSISTANT','推荐亲子路线：东门 → 湖畔步道 → 自然博物馆，全程约 2 小时。','[{"chunkId":7,"documentTitle":"游览路线指南","source":"亲子路线章节","snippet":"亲子路线建议从东门进入，先游览湖畔步道，再参观自然博物馆，全程约 2 小时。"}]','2026-11-21 14:02:18'),
(5,2,'VISITOR','这条路线大概需要多长时间？',NULL,'2026-11-21 14:04:00'),
(6,2,'ASSISTANT','亲子路线全程约 2 小时。','[{"chunkId":7,"documentTitle":"游览路线指南","source":"亲子路线章节","snippet":"亲子路线全程约 2 小时。"}]','2026-11-21 14:04:10'),
(7,3,'VISITOR','景区有哪些历史文化景点？',NULL,'2026-11-22 10:30:00'),
(8,3,'ASSISTANT','主要历史文化景点包括古城墙与文庙。','[{"chunkId":null,"documentTitle":null,"source":"景区有哪些历史文化景点？","snippet":"主要历史文化景点包括古城墙与文庙。"}]','2026-11-22 10:30:22');

-- 6. feedback（3 条，rating 1~5）
INSERT INTO `feedback` (`id`,`conversation_id`,`rating`,`created_at`) VALUES
(1,1,5,'2026-11-20 09:17:00'),
(2,2,4,'2026-11-21 14:06:00'),
(3,3,5,'2026-11-22 10:33:00');

-- ============================================================
-- 逻辑主外键自检（以下 SELECT 均应返回 0 行）
-- 1) message.conversation_id → conversation.id
-- SELECT m.id FROM message m LEFT JOIN conversation c ON m.conversation_id=c.id WHERE c.id IS NULL;
-- 2) feedback.conversation_id → conversation.id
-- SELECT f.id FROM feedback f LEFT JOIN conversation c ON f.conversation_id=c.id WHERE c.id IS NULL;
-- 3) conversation.visitor_ref → visitor_user.username
-- SELECT c.id FROM conversation c LEFT JOIN visitor_user u ON c.visitor_ref=u.username WHERE u.id IS NULL;
-- 4) kb_chunk.document_id → kb_document.id
-- SELECT kc.id FROM kb_chunk kc LEFT JOIN kb_document kd ON kc.document_id=kd.id WHERE kd.id IS NULL;
-- 5) route_spot.route_id → route.id
-- SELECT rs.id FROM route_spot rs LEFT JOIN route r ON rs.route_id=r.id WHERE r.id IS NULL;
-- 6) route_spot.source_ref → kb_chunk.id（格式 kb_chunk:<id>）
-- SELECT rs.id FROM route_spot rs LEFT JOIN kb_chunk kc ON rs.source_ref=CONCAT('kb_chunk:',kc.id) WHERE kc.id IS NULL;
-- 7) document_permission.document_id → kb_document.id
-- SELECT dp.id FROM document_permission dp LEFT JOIN kb_document kd ON dp.document_id=kd.id WHERE kd.id IS NULL;
-- 8) kb_document.uploader_id → admin_user.id
-- SELECT kd.id FROM kb_document kd LEFT JOIN admin_user au ON kd.uploader_id=au.id WHERE au.id IS NULL;
-- 9) message.sources 内 chunkId → kb_chunk.id（知识库命中项；FAQ 命中为 null 跳过）
-- 需应用层或 JSON_TABLE 校验，本批种子引用的 chunkId=7 已存在。
-- ============================================================
