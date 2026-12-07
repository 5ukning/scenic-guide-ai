-- ============================================================
-- 建表迁移脚本（v2.0 导览主链路 · T-V2-02）
-- 版本号：v2.0.0-SNAPSHOT
-- 编号说明：V20261207001，仅新增文件，不修改历史脚本
-- 设计依据：doc 外部资料《07-功能描述文档》§6 数据模型；sga-v2/01-方案设计.md §3
-- 数据库：MySQL 8.0，utf8mb4；主键统一 BIGINT 自增
-- 外键：全部逻辑外键，DDL 不加 FOREIGN KEY（沿用 v1.0 定稿）
-- 说明：本脚本与 backend/src/main/resources/db/migration/V6__guide_core.sql 内容一致
-- ============================================================

-- 1. poi 节点（入口/枢纽/山峰/观景/水景/路段/设施/交通/岔口/地标/打卡点/终点）
CREATE TABLE `poi` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `node_code` VARCHAR(8) NOT NULL COMMENT '节点编号，来自 05-节点数据表.csv，如 E1/H1/P1',
  `name` VARCHAR(64) NOT NULL COMMENT '节点名称',
  `type` VARCHAR(12) NOT NULL COMMENT '类型：入口/枢纽/山峰/观景/水景/路段/设施/交通/岔口/地标/打卡点/终点',
  `trail` VARCHAR(64) DEFAULT NULL COMMENT '所属登山道，多值用英文分号分隔',
  `area` VARCHAR(32) DEFAULT NULL COMMENT '所属景区',
  `elev_m` DECIMAL(6,1) DEFAULT NULL COMMENT '海拔（米），未知为 NULL',
  `lat` DECIMAL(10,6) DEFAULT NULL COMMENT '纬度，coord_status=待标定 时为空',
  `lng` DECIMAL(10,6) DEFAULT NULL COMMENT '经度，coord_status=待标定 时为空',
  `coord_status` VARCHAR(8) NOT NULL DEFAULT '待标定' COMMENT '坐标状态：POI/实测/待标定/待核实',
  `confidence` VARCHAR(4) NOT NULL DEFAULT '中' COMMENT '置信度：高/中/低',
  `source_note` VARCHAR(128) DEFAULT NULL COMMENT '来源说明',
  `entry_group` VARCHAR(8) DEFAULT NULL COMMENT '入口分组：OFFICIAL 官方 5 个 / EXTRA 编外 3 个；非入口为 NULL',
  `transfer` VARCHAR(128) DEFAULT NULL COMMENT '到达方式（入口专用）：地铁/公交/自驾',
  `feature` VARCHAR(128) DEFAULT NULL COMMENT '一句特征（入口选择页展示）',
  `note_line` VARCHAR(64) DEFAULT NULL COMMENT '讲解一句话档（≤30 字）',
  `note_para` VARCHAR(255) DEFAULT NULL COMMENT '讲解一段话档（80–120 字）',
  `note_deep` TEXT COMMENT '讲解深度档（300 字以上）',
  `ttl_days` INT DEFAULT NULL COMMENT '设施信息有效期（天），超期提示"以现场为准"',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '同类型内排序号',
  `status` VARCHAR(12) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED/DISABLED',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_poi_node_code` (`node_code`),
  KEY `idx_poi_type` (`type`),
  KEY `idx_poi_entry_group` (`entry_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导览节点（POI）';

-- 2. edge 路段（按"段"存，不按"路线"存；同段可被多条路线复用）
CREATE TABLE `edge` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `from_poi_id` BIGINT NOT NULL COMMENT '起点节点（逻辑外键 poi.id）',
  `to_poi_id` BIGINT NOT NULL COMMENT '终点节点（逻辑外键 poi.id）',
  `name` VARCHAR(64) DEFAULT NULL COMMENT '路段名称，如"好汉坡"',
  `distance_m` INT NOT NULL COMMENT '分段里程（米）',
  `ascent_m` INT NOT NULL DEFAULT 0 COMMENT '分段累计爬升（米）',
  `descent_m` INT NOT NULL DEFAULT 0 COMMENT '分段累计下降（米）',
  `duration_min` INT NOT NULL COMMENT '分段耗时（分钟，上行口径）',
  `surface` VARCHAR(8) NOT NULL DEFAULT 'MIXED' COMMENT '路面：PAVED 柏油/STEP 台阶/DIRT 土路/MIXED 混合',
  `difficulty` TINYINT NOT NULL DEFAULT 2 COMMENT '难度 1–5',
  `seasonal` TINYINT NOT NULL DEFAULT 0 COMMENT '是否季节性路段：1 是，0 否',
  `closed` TINYINT NOT NULL DEFAULT 0 COMMENT '是否封闭：1 封闭，0 通行',
  `close_reason` VARCHAR(128) DEFAULT NULL COMMENT '封闭原因',
  `bidirectional` TINYINT NOT NULL DEFAULT 1 COMMENT '是否双向可通行：1 是，0 否（仅 from→to）',
  `source_note` VARCHAR(128) DEFAULT NULL COMMENT '数据来源说明，推算值须注明',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_edge_from_to` (`from_poi_id`,`to_poi_id`),
  KEY `idx_edge_to` (`to_poi_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='路网分段（Edge）';

-- 3. poi_note 讲解来源（三档：1 一句话 / 2 一段话 / 3 深度）
CREATE TABLE `poi_note` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `poi_id` BIGINT NOT NULL COMMENT '节点 ID（逻辑外键 poi.id）',
  `level` TINYINT NOT NULL COMMENT '档位：1 一句话 / 2 一段话 / 3 深度',
  `text` TEXT NOT NULL COMMENT '讲解正文',
  `source` VARCHAR(128) NOT NULL COMMENT '来源标注，如"03-核心节点与打卡点.md"',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_poi_note_poi_level` (`poi_id`,`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='节点讲解（三档 + 来源）';

-- 4. trip 一次游览
CREATE TABLE `trip` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `visitor_id` BIGINT NOT NULL COMMENT '游客 ID（逻辑外键 visitor_user.id）',
  `entry_poi_id` BIGINT NOT NULL COMMENT '锚定入口（逻辑外键 poi.id），全程不变',
  `start_at` DATETIME NOT NULL COMMENT '开始时间',
  `end_at` DATETIME DEFAULT NULL COMMENT '结束时间',
  `state` VARCHAR(12) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/FINISHED/ABANDONED',
  `change_count` INT NOT NULL DEFAULT 0 COMMENT '路线变更次数（分队不计入）',
  `decision_count` INT NOT NULL DEFAULT 0 COMMENT '已弹出的决策卡次数（全程 ≤3）',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_trip_visitor` (`visitor_id`,`start_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游览行程';

-- 5. plan 计划版本（版本化，旧版永不删除）
CREATE TABLE `plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `trip_id` BIGINT NOT NULL COMMENT '所属行程（逻辑外键 trip.id）',
  `version` INT NOT NULL COMMENT '版本号，从 1 递增',
  `based_on_id` BIGINT DEFAULT NULL COMMENT '派生自哪个版本（逻辑外键 plan.id）',
  `branch_poi_id` BIGINT DEFAULT NULL COMMENT '分叉点节点（逻辑外键 poi.id），变更时用户所在节点',
  `target_poi_id` BIGINT NOT NULL COMMENT '目标节点（逻辑外键 poi.id）',
  `exit_poi_id` BIGINT DEFAULT NULL COMMENT '计划出口（逻辑外键 poi.id），空表示原路返回',
  `name` VARCHAR(32) NOT NULL COMMENT '方案名：轻松看景/登顶/玩水/折返/分队A…',
  `reason` VARCHAR(12) NOT NULL DEFAULT 'USER' COMMENT '变更原因：USER/BODY/WEATHER/CLOSURE/TIME/SPLIT/RESTORE',
  `status` VARCHAR(12) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/SUPERSEDED/COMPLETED/ABANDONED',
  `group_tag` VARCHAR(4) DEFAULT NULL COMMENT '分队标记：A/B；未分队为 NULL',
  `total_distance_m` INT NOT NULL DEFAULT 0 COMMENT '总里程（米）',
  `total_ascent_m` INT NOT NULL DEFAULT 0 COMMENT '累计爬升（米）',
  `total_duration_min` INT NOT NULL DEFAULT 0 COMMENT '预计总耗时（分钟）',
  `planned_start_at` DATETIME DEFAULT NULL COMMENT '计划出发时刻',
  `eta_at` DATETIME DEFAULT NULL COMMENT '预计到达目标时刻',
  `latest_retreat_at` DATETIME DEFAULT NULL COMMENT '最晚下撤时刻 = 闭园 − 返程耗时 − 30 分钟余量',
  `meet_poi_id` BIGINT DEFAULT NULL COMMENT '分队汇合节点（逻辑外键 poi.id）',
  `meet_at` DATETIME DEFAULT NULL COMMENT '分队约定汇合时刻',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plan_trip_version` (`trip_id`,`version`),
  KEY `idx_plan_trip_status` (`trip_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游览计划版本';

-- 6. plan_leg 计划的段（路线条的每一段）
CREATE TABLE `plan_leg` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_id` BIGINT NOT NULL COMMENT '所属计划（逻辑外键 plan.id）',
  `seq` INT NOT NULL COMMENT '段序号，从 1 开始',
  `from_poi_id` BIGINT NOT NULL COMMENT '段起点（逻辑外键 poi.id）',
  `to_poi_id` BIGINT NOT NULL COMMENT '段终点（逻辑外键 poi.id）',
  `edge_id` BIGINT DEFAULT NULL COMMENT '对应路段（逻辑外键 edge.id），虚拟段为空',
  `distance_m` INT NOT NULL COMMENT '分段里程（米）',
  `ascent_m` INT NOT NULL DEFAULT 0 COMMENT '分段爬升（米）',
  `duration_min` INT NOT NULL COMMENT '分段耗时（分钟）',
  `arrive_at` DATETIME DEFAULT NULL COMMENT '预计到达该段终点时刻',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plan_leg_plan_seq` (`plan_id`,`seq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='计划分段';

-- 7. progress 进度（分队时一 plan 一行，互不干扰）
CREATE TABLE `progress` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `trip_id` BIGINT NOT NULL COMMENT '所属行程（逻辑外键 trip.id）',
  `plan_id` BIGINT NOT NULL COMMENT '对应计划（逻辑外键 plan.id）',
  `current_poi_id` BIGINT NOT NULL COMMENT '当前所在节点（逻辑外键 poi.id）',
  `checked_codes` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '已到达节点编号，英文逗号分隔',
  `walked_m` INT NOT NULL DEFAULT 0 COMMENT '已走里程（米），单调不减',
  `elapsed_s` INT NOT NULL DEFAULT 0 COMMENT '已用时（秒）',
  `steps` INT NOT NULL DEFAULT 0 COMMENT '步数（估算或传感器）',
  `base_steps` INT NOT NULL DEFAULT 0 COMMENT '步数基数（入园前），用于微信运动口径扣除',
  `steps_source` VARCHAR(12) NOT NULL DEFAULT 'ESTIMATE' COMMENT '步数口径：ESTIMATE/SENSOR/WECHAT',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_progress_plan` (`plan_id`),
  KEY `idx_progress_trip` (`trip_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行进进度';

-- 8. realtime_status 实时状态（封闭/天气/临时管制）
CREATE TABLE `realtime_status` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `target_type` VARCHAR(8) NOT NULL COMMENT '对象类型：POI/EDGE/TRAIL/ENTRY',
  `target_code` VARCHAR(16) DEFAULT NULL COMMENT '对象编号：poi.node_code 或 edge.id 或登山道名',
  `status` VARCHAR(8) NOT NULL COMMENT '状态：NORMAL/CLOSED/RISK',
  `title` VARCHAR(64) NOT NULL COMMENT '提示标题，如"泰山涧步道封闭"',
  `detail` VARCHAR(255) DEFAULT NULL COMMENT '说明与依据',
  `effective_from` DATETIME NOT NULL COMMENT '生效开始',
  `effective_to` DATETIME DEFAULT NULL COMMENT '生效结束，空表示长期',
  `operator` VARCHAR(32) DEFAULT NULL COMMENT '录入人',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_realtime_target` (`target_type`,`target_code`),
  KEY `idx_realtime_window` (`effective_from`,`effective_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实时状态与临时管制';

-- 9. visit_wishlist 下次清单
CREATE TABLE `visit_wishlist` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `visitor_id` BIGINT NOT NULL COMMENT '游客 ID（逻辑外键 visitor_user.id）',
  `poi_id` BIGINT NOT NULL COMMENT '节点 ID（逻辑外键 poi.id）',
  `source_trip_id` BIGINT DEFAULT NULL COMMENT '来源行程（逻辑外键 trip.id）',
  `created_at` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wishlist_visitor_poi` (`visitor_id`,`poi_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='下次清单';
