-- ============================================================
-- 打卡日志（v2.0 结算口径 · T-V2-11）
-- 编号说明：Flyway V8，仅新增文件，不修改历史脚本（V6 建表 / V7 种子）
-- 为什么需要这张表：成绩单要「计划 vs 实际」的逐段用时，progress 只存累计值，
-- 没有每站到达时刻就无法还原真实分段耗时；按比例分摊属于编造数据，故单表记录。
-- 数据库：MySQL 8.0，utf8mb4
-- ============================================================

CREATE TABLE IF NOT EXISTS `checkin_log`
(
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `trip_id`    BIGINT      NOT NULL COMMENT '行程 ID',
    `plan_id`    BIGINT      NOT NULL COMMENT '计划 ID',
    `poi_id`     BIGINT      NOT NULL COMMENT '节点 ID',
    `node_code`  VARCHAR(16) NOT NULL COMMENT '节点编号（快照，节点改名不影响历史）',
    `source`     VARCHAR(16) NOT NULL DEFAULT 'CHECKIN' COMMENT '来源：CHECKIN 打卡 / ADJUST 校正补齐',
    `checked_at` DATETIME    NOT NULL COMMENT '到达时刻',
    PRIMARY KEY (`id`),
    KEY `idx_checkin_trip_plan` (`trip_id`, `plan_id`),
    KEY `idx_checkin_poi` (`poi_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='打卡日志：逐站到达时刻，供成绩单分段用时与后续决策使用';
