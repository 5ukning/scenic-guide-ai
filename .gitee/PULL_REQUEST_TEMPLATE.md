## 变更说明

<!-- 说明本次 PR 做了什么、为什么做；必须与 feat/fix/refactor 等提交类型对应。 -->

## 关联任务

<!-- 例如：T-C05 工程化配置 / Closes #123 -->

## 改动范围

- [ ] 仅涉及本任务授权目录，未跨模块修改
- [ ] 接口字段与仓库根目录 `api.yaml` 一致，无私有字段
- [ ] 无写死密钥、账号、绝对路径；敏感值走环境变量
- [ ] 未修改 `pom.xml` / `package.json` / 全局路由 / 全局样式 / 迁移历史脚本（如已修改，请在下方说明原因并经组长确认）

## 自检清单

- [ ] 本地 `npm run lint` 通过（前端）
- [ ] 本地 `npm run format:check` 通过（前端）
- [ ] 本地 `npm run test` 通过（前端）
- [ ] 本地 `npm run build` 通过（前端）
- [ ] 本地 `mvn spotless:check` 通过（后端）
- [ ] 本地 `mvn test` 通过（后端）
- [ ] `git diff --check` 无空白错误
- [ ] CI 流水线（`.workflow/ci.yml`）通过

## 审核要求

- [ ] 本 PR 由开发者本人 + 另外一名团队成员共 2 人审核通过
- [ ] 目标分支为 `dev`；`main` 只接受来自 `dev` 的合并
- [ ] 合并方式使用 squash merge

<!-- PR 由真人在 Gitee 网页端创建与合并，AI 不得代为操作。 -->
