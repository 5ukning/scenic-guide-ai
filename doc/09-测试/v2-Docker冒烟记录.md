# v2.0 Docker 部署冒烟记录（T-V2-28）

| 项 | 值 |
| --- | --- |
| 结论 | **阻塞（环境原因），未完成实跑** |
| 时间 | 2026-12-07 22:2x |
| 环境 | Windows 11 · 非管理员账户 · Docker Desktop（per-user 安装）· Docker Compose v5.5.1 |
| 阻塞点 | Docker 引擎无法启动：`com.docker.backend` 拉起 `wsl.exe` 时被安全策略黑名单拦截 |

## 一、阻塞证据

```
PS> Start-Process "…\DockerDesktop\Docker Desktop.exe"
ALIVE pid=20200
com.docker.backend
PROGRAM BLOCKED BY SECURITY POLICY - The sandbox prevented a program on the configured
Program Blacklist from starting:
  - wsl.exe (C:\WINDOWS\System32\wsl.exe)

PS> docker version
failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine;
check if the path is correct and if the daemon is running
```

Docker Desktop 用 WSL2 后端，`wsl.exe` 在黑名单里 → 引擎起不来 → `docker compose up` 无法执行。
这不是仓库配置问题，**未反复重试**（按约定：环境阻断即停手上报）。

解除方式（需用户操作，二选一）：

1. 安全中心 → 命令安全 → 程序黑名单 移除 `wsl.exe`，然后手动启动 Docker Desktop；
2. 或改用 Hyper-V 后端（Docker Desktop → Settings → General → 取消 "Use the WSL 2 based engine"）。

## 二、已完成的前置校验（不需要引擎即可验证的部分）

| 检查 | 方法 | 结果 |
| --- | --- | --- |
| compose 变量全部可解析 | `docker compose config` | 通过（exit 0），4 个服务：mysql / backend / frontend / nginx |
| 端口不冲突 | 本机 8080（本地后端）、3306（本地 MySQL）、5173（Vite dev）已被占用 | 冒烟改用 **18080 / 13306 / 8081** |
| `.env` 已生成且被忽略 | `git check-ignore .env` | 通过；`.env.example` 保持入库 |
| Flyway 迁移文件齐全 | `ls backend/src/main/resources/db/migration` | `V1…V9` 连续无缺口，prod `flyway.locations=classpath:db/migration`、`FLYWAY_ENABLED=true` |
| 迁移顺序可自洽 | 人工比对 | V5 换梧桐山种子 → V6 建导览 9 表 → V7 灌 68 节点/48 路段/71 讲解 → V8 打卡表 → V9 讲解补档；V6/V7 用 `node_code` 子查询引用，不依赖自增顺序 |
| 请求链路 | 读 `nginx.conf` + 前端 `Dockerfile` | `nginx:80 → frontend:4173`（`vite preview` 托 dist）；`/api/ → backend:8080`；`VITE_API_BASE_URL=/api` 构建期注入，前后端同源无跨域 |
| 镜像构建脚本 | 读两个 `Dockerfile` | 后端 `maven:3.9-eclipse-temurin-17` 多阶段 `-DskipTests package` → `temurin-17-jre-alpine`；前端 `node:24-alpine` `npm ci && npm run build` → `vite preview` |
| 健康检查 | `docker-compose.yml` | mysql `mysqladmin ping`，12 次 × 10s；backend `depends_on: service_healthy` |

## 三、引擎可用后的执行清单（照抄即可）

```bash
cd D:/scenic-guide-ai
# .env 已就绪（端口 18080/13306/8081），如需重建：cp .env.example .env 后填值

time docker compose up -d --build          # 首次构建约 5–8 分钟（Maven 依赖 + npm ci）
docker compose ps                           # 期望 4 个服务 Up / healthy
curl http://localhost:18080/actuator/health # 期望 {"status":"UP"}
curl http://localhost:8081/                 # 期望返回前端首页 HTML
```

### 冒烟动线（对应十项验收的主链路）

| 步 | 命令 / 动作 | 期望 |
| --- | --- | --- |
| 1 | 打开 `http://localhost:8081` → `visitor01/123456` | 进入入口选择 |
| 2 | `GET :18080/api/poi/entries` | 200，8 个入口 |
| 3 | `POST :18080/api/trip {"entryId":1}` → `GET …/plan-options` | 200，SUMMIT / HALF |
| 4 | 生成计划 → 打卡两次 → `GET …/guidance` | `remainingM` 单调递减 |
| 5 | `POST …/finish` → `GET …/summary` | `completed=false`，stats 有值 |
| 6 | `mysql -h127.0.0.1 -P13306 -usc… -e "show tables"` | 22 张表，含 `poi/edge/poi_note/trip/plan/plan_leg/progress/checkin_log/realtime_status/visit_wishlist` |
| 7 | `select version,description,success from flyway_schema_history order by installed_rank` | V1–V9 全部 `success=1` |

### 记录用指标（执行时补填）

| 指标 | 值 |
| --- | --- |
| 首次 `--build` 耗时 | 待填 |
| 4 服务 Up 耗时 | 待填 |
| Flyway 迁移耗时（V1–V9） | 待填 |
| 后端 health UP 耗时 | 待填 |
| 主链路走通耗时 | 待填 |
| 踩坑 | 待填（已知：容器内 `LLM_PROVIDER=local` 指向 `host.docker.internal:11434`，本机无 Ollama 时问答降级为回页面数字，属预期） |

## 四、对交付的影响

- Docker 冒烟只影响「一键演示」这条路径；本地开发路径（§6）与代码质量门（205 后端单测 / 33 前端 vitest / 十项验收 10/10）均已独立通过。
- 演示若现场没有 Docker，走 §6 本地启动即可，演示脚本不变。

## 五、补充：按用户决定，不执行 Docker，改本地直跑

2026-12-07 22:15 用户明确「不跑 docker 部署，直接跑前后端和数据库」。因此本节替代上文第三、四节，
Docker 路径保留为**可选**（记录不删，便于换机或上云时照单执行）。

本地三端实测状态（截至 22:14）：

| 组件 | 进程 / 端口 | 版本 / 检查 | 结果 |
| --- | --- | --- | --- |
| MySQL | PID 19508 · 3306 | `SELECT VERSION()` | `8.0.46`，库 `sga_v2_check`（v2 全量数据） |
| 后端 | PID 8396 · 8080 | `GET /actuator/health` | `{"status":"UP"}`，跑的是含置灰修复的最新 dev 代码 |
| 前端 | PID 17144 · 5173 | `GET /` | 200；模块已含 `/admin/realtime` 等 v2 路由 |
| 前后端联通 | Vite 代理 → 8080 | `GET 5173/api/chat/welcome` | `code:0`，三项文案正常返回 |

启动命令（本地直跑，dev profile 关闭 Flyway，数据靠 `sql/` 手工导入）：

```bash
# 1. MySQL：由计划任务 MySQL80 托管，未起时 Start-ScheduledTask -TaskName MySQL80
# 2. 后端（DB 指向 v2 库 sga_v2_check）
cd D:/scenic-guide-ai/backend
DB_URL="jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai" \
DB_USERNAME=root DB_PASSWORD='<root 密码>' JWT_SECRET='0123456789abcdef0123456789abcdef' \
SERVER_PORT=8080 mvn -B spring-boot:run

# 3. 前端
cd D:/scenic-guide-ai/frontend && npm run dev      # http://localhost:5173
```

演示账号：游客 `visitor01 / 123456`（导览主链路）、`visitor02 / 123456`；管理端 `admin / 123456`、`operator01 / 123456`。

### 顺带发现（未改，留待确认）

欢迎语配置 `system_config.welcome_message` 仍是 v1 口径「您好，欢迎来到**青岚山**景区智能导览」，
而 v2.0 数据已整体换成**梧桐山**。这句出现在登录后的欢迎页，属对外文案不一致；
可按需在管理端「欢迎语配置」里直接改（数据改动，不动代码），或加一条迁移把种子一并改掉。
