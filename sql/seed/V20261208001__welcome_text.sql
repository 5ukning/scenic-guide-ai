-- V10：修正欢迎语文案（T-V2-29）
--
-- 背景：v1 的种子把景区名写成「青岚山」，V5 整体换成梧桐山数据时漏了 system_config 这三条。
-- 结果对话页首屏写着「欢迎来到青岚山景区」，首页却全是大梧桐 943.7 米，同一产品两座山。
--
-- 口径：
-- 1. welcome_message 只报身份与能答什么，不报「景区名 + 智能导览」这种系统话术；
-- 2. 不再引导「选择感兴趣的主题」——v2 的兴趣标签推荐已不在主链路，改为引导看三条主路线。
UPDATE `system_config`
SET `config_value` = '您好，我是梧桐山导览助手。路线、花期、厕所在哪、几点下山不赶，都可以问我。'
WHERE `config_key` = 'welcome_message';

UPDATE `system_config`
SET `config_value` = '先看三条主路线，挑一条再决定要不要生成行程。'
WHERE `config_key` = 'welcome_first_tip';
