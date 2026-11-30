-- 修复 route_spot 缺 created_at 导致种子脚本 ERROR 1054 的问题
-- 按约定只新增迁移文件，不修改历史脚本；种子脚本保持不变
ALTER TABLE `route_spot`
  ADD COLUMN `created_at` DATETIME NOT NULL COMMENT '创建时间';
