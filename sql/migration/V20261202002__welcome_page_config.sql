-- 欢迎页三项文案默认值：已有配置不覆盖（幂等）
-- 与 backend/src/main/resources/db/migration/V4__welcome_page_config.sql 保持一致
INSERT INTO `system_config` (`config_key`, `config_value`, `updated_at`)
SELECT 'welcome_first_tip', '选择感兴趣的主题，为你生成专属游览路线。', NOW()
WHERE NOT EXISTS (SELECT 1 FROM `system_config` WHERE `config_key` = 'welcome_first_tip');

INSERT INTO `system_config` (`config_key`, `config_value`, `updated_at`)
SELECT 'welcome_disclaimer', 'AI 回答仅供参考，游玩信息以景区现场公告为准。', NOW()
WHERE NOT EXISTS (SELECT 1 FROM `system_config` WHERE `config_key` = 'welcome_disclaimer');
