# Scenic-Guide-AI（梧桐山智能导览系统）v2.0.0

> 🌐 在线演示：http://120.76.57.143 （Docker Compose 部署，大模型走云端 API）
>
> 演示账号（密码均为 `123456`）：管理员 `admin`、`operator01`；游客 `visitor01`、`visitor02`

**梧桐山智能导览系统**：先让人在家看懂这座山（路线、景点、实用信息），再陪人走完这条路（入口锚定、节点打卡、剩余里程、变更与成绩单）。对话是副功能，随时可问，但不替用户做决定。

不需要定位授权、不需要先登录：首页、路线库、节点讲解都是公开内容；只有开始行程、收藏、查看我的才要账号。

项目采用 B/S 架构，前后端分离。导览主链路完全由后端图计算驱动（Dijkstra 权重为步行分钟），不依赖 GPS；问答支持本地 Ollama 与云端 API（OpenAI 兼容，如智谱 GLM、DeepSeek）双模式，未接模型时也能用知识库检索回答。

---

## 0. v2.0 变更速览（相对 v1.0）

| 变化 | v1.0 | v2.0 |
| --- | --- | --- |
| 产品定位 | 问答客服（路线推荐是配角） | **进山之后的导览**：路线引导为主链路，对话降为副功能 |
| 是否依赖定位 | — | **完全不依赖**：入口锚定 + 节点打卡 + 图计算，无 GPS 也能用 |
| 数据模型 | 12 张表（FAQ / 文档 / 会话 / 统计） | +10 张：`poi` `edge` `poi_note` `trip` `plan` `plan_leg` `progress` `checkin_log` `realtime_status` `visit_wishlist` |
| 种子数据 | 通用 FAQ | **梧桐山实景**：68 节点 / 48 路段 / 71 条三档讲解（核心 20 节点三档齐全） |
| 接口 | 40 个 operation | 79 个，新增/改造 38 个（见 `doc/v2.0/接口索引.md`） |
| 页面 | 问答、知识库、统计 | +**首页（内容展示）**、路线库、节点讲解、入口选择、方案、行进页、变更确认、成绩单、分享卡、我的行程、节点/路段/实时状态维护 |
| 导航 | 页内 Tab | 手机底部四 Tab（首页/路线/对话/我的）；PC 左侧栏（可折叠成图标条）+ 历史会话 |
| 登录 | 全站要求登录 | 内容页免登录可读，仅「开始行程 / 我的」需要账号 |
| 质量 | 手工验证 | 后端 **206** 条单测、前端 **33** 条 vitest、十项验收 **10/10**（见 `doc/09-测试/`） |

v2.0 文档：`doc/v2.0/`（需求摘要 / 设计说明 / 接口索引 / 演示脚本 / 讲解三档校核表 /
`界面原型/`——16 张实际运行截图，手机 6 张 + 桌面 4 张为最终 UI，行进链路 6 张为早期视觉演示）。

---

## 1. 项目范围

| 角色 | 主要功能 |
| --- | --- |
| 游客（免登录） | 看首页景区概况、三条主路线、必看 8 处、实用信息；读节点三档讲解；问一句 |
| 游客（登录后） | 入口锚定 → 方案选择 → 行进打卡 → 变更确认 → 成绩单 → 分享卡；我的行程与恢复；收藏下次想去 |
| 景区管理员 | 知识库维护、FAQ 管理、路线配置、欢迎语配置、节点/路段维护、实时封闭录入、运营统计 |

| 模块 | 功能 |
| --- | --- |
| M0 内容展示 | `/home` 景区概况 + 三条主路线 + 必看 8 处 + 实用信息；`/spot/:id` 节点三档讲解（不依赖行程） |
| M1 知识库管理 | 上传 / 编辑 / 删除 txt、md、pdf；自动切片建索引；FAQ 批量导入（失败行明细） |
| M2 智能问答 | 基于知识库回答并标注来源；历史会话管理；带行程上下文时能答「现在还剩多远」，但只答不代办 |
| M3 路线导览 | 8 入口锚定、Dijkstra 算路、不可达方案置灰并给原因、节点打卡推进、剩余里程只减不增 |
| M4 变更与结算 | 变更预览（只算不写）→ 确认落库；原计划永久保留可恢复；未到顶也结算并标注；canvas 分享卡 |
| M5 后台管理 | 登录鉴权、知识库权限、欢迎语配置、节点/路段/实时状态维护、运营统计 |

---

## 2. 技术栈

> 版本写到大版本即可；精确版本由 `pom.xml`、`package-lock.json` 和 Docker 镜像标签锁定，禁止写“最新版”。
> 当前项目版本：`v2.0.0`。

| 项目 | 选型与版本 |
| --- | --- |
| 后端框架 / 运行环境 | Spring Boot 3.3 + JDK 17 + Maven 3.9 |
| 前端框架 / 运行环境 | Vue 3.5 + Vite 7 + TypeScript 5 + Node 24 LTS |
| UI 组件库 | Element Plus 2 + ECharts 5 |
| 数据库 | MySQL 8.0（使用 `ngram` 中文全文索引） |
| 检索方案 | 本地关键词检索：MySQL `FULLTEXT` + `ngram` 分词 |
| 大模型 | 双模式：云端 API（智谱 GLM / DeepSeek 等 OpenAI 兼容端点）或本地 Ollama（`qwen2.5:3b-instruct`），`LLM_PROVIDER` 环境变量切换，见 4.3 |
| ORM | MyBatis-Plus 3.5 |
| 数据库迁移 | Flyway 10 |
| 鉴权 | Spring Security 6 + JWT |
| 返回格式 | `Result<T>` + `ErrorCode` 枚举 + `PageResult<T>` |
| 接口文档 | springdoc-openapi 2（Swagger UI） |
| 文档解析 | Apache Tika 2 |
| 测试 | JUnit 5 + Mockito（后端 206 条）；Vitest（前端 33 条） |
| 导览算法 | Dijkstra，权重为 `edge.duration_min`（步行分钟），60s 图快照缓存，写入即失效 |
| 部署 | Docker + Docker Compose + Nginx |
| 代码规范 | 前端 ESLint + Prettier；后端 Spotless；pre-commit |

---

## 3. 目录约定

```text
scenic-guide-ai/
├── backend/                         # Spring Boot 后端
│   └── src/main/java/com/scenic/guide/
│       ├── common/                  # Result / PageResult / ErrorCode
│       ├── config/                  # MybatisPlusConfig / SecurityConfig
│       ├── security/                # JWT 鉴权
│       └── modules/                 # 按业务纵切
│           ├── knowledge/           # M1 知识库（FAQ 样板链路）
│           ├── chat/                # M2 问答（含行程上下文）
│           ├── route/               # M3 推荐路线
│           ├── guide/               # M0/M3/M4 导览核心：poi / edge / graph / plan / trip / progress
│           ├── stats/               # 统计与反馈
│           └── admin/               # M5 后台（登录 / 配置 / 导览维护）
├── frontend/                        # Vue3 前端
│   └── src/
│       ├── views/home/              # 首页（内容展示）
│       ├── views/guide/             # 入口、方案、行进页、节点卡、成绩单、变更、分享卡
│       ├── views/chat/              # 对话（独立页）
│       ├── views/route/             # 三条主路线
│       ├── common/                  # DesktopSidebar / MobileTabBar / permission / trails
│       ├── styles/                  # main.css（手机基线）+ desktop.css（≥960px）
│       ├── api/ router/ stores/     # 接口封装 / 路由 / Pinia
│       └── tests/                   # Vitest（33 条）
├── doc/
│   ├── v2.0/                        # 需求摘要 / 设计说明 / 接口索引 / 演示脚本 / 讲解三档校核表
│   ├── 09-测试/                     # v2 验收用例 / 测试报告 / Docker 冒烟记录
│   └── v1.0归档/                    # v1 需求、设计、评分标准（界面原型资产已清理）
├── api.yaml                         # OpenAPI 3.0 契约，79 个 operation，纳入 Git
├── sql/migration/ + sql/seed/       # dev 手工初始化脚本（prod 走 Flyway V1–V10）
├── docker-compose.yml / nginx.conf  # 可选的一键部署路径
├── deploy/                          # 部署环境变量模板
├── AGENTS.md                        # AI 编码边界规则
└── README.md
```
> 注意：接口契约固定放在仓库根目录 `api.yaml`，随仓库分发，禁止另建副本；迁移脚本只新增，命名 `V<日期><序号>__<说明>.sql`。v1 冻结基线见 `doc/v1.0归档/03-协作/骨架冻结记录.md`（历史材料，不作为 v2 口径）。

---

## 4. 环境准备

**推荐本地直跑**：前端热更新、后端改完即重启，无需 Docker；Docker 路径作为可选（换机 / 上云时用），见 §5。

| 工具 | 版本要求 | 校验命令 | 用途 |
| --- | --- | --- | --- |
| JDK | 17 | `java -version` | 后端编译运行 |
| Maven | 3.9+ | `mvn -v` | 后端构建 |
| Node | 22+（本机 22/24 均可） | `node -v` | 前端 dev server |
| MySQL | 8.0 | `mysql --version` | v2 库 `sga_v2_check`（22 张表） |
| Ollama（可选） | 0.4+ | `ollama -v` | 本地大模型，不装也能用（问答走知识库检索） |
| Docker + Compose（可选） | 24+ / v2 | `docker compose version` | 一键部署，见 §5 |

> 数据库名按 profile 区分：**dev 用 `sga_v2_check`**（v2 全量数据：68 节点 / 48 路段 / 149 条讲解），
> `scenic_guide` 是 v1 库，没有 `poi` 表，别连错。dev profile 关闭 Flyway，表与种子靠 `sql/` 手工导入一次（见 6.2）。

---

## 5. Docker 部署（可选路径）

> **当前状态**：Docker 路径在本机未实跑通过——Docker Desktop 以 WSL2 为后端，`wsl.exe` 被安全策略拦截；按约定未反复重试。
> 本机开发与演示请走 §6 本地直跑。本节保留给换机 / 上云时照单执行，配置已做 `docker compose config` 静态校验。

入口是仓库根目录的 `docker-compose.yml`，编排 4 个服务：MySQL 8.0、后端、前端静态站点（Vite preview）、Nginx 统一网关。
prod profile 下 Flyway 自动执行 `V1`–`V10`（V5 换梧桐山种子 → V6 建导览表 → V7 灌数据 → V8 打卡日志 → V9 讲解补档 → V10 欢迎语），无需手动初始化。
端口按 `.env` 避让本地服务：`18080`（后端）/ `13306`（MySQL）/ `8081`（Nginx）。

### 5.1 第一步：准备 .env 文件

仓库根目录有 `.env.example` 模板，复制一份并填写真实值：

```bash
cp .env.example .env
```

`.env` 已被 `.gitignore` 忽略，**不会提交**，可放心填本地密码。逐项说明：

```dotenv
# ===== MySQL（必填两项密码）=====
MYSQL_ROOT_PASSWORD=<设置 root 强密码>
MYSQL_DATABASE=scenic_guide          # 库名，默认即可
MYSQL_USER=scenic                    # 应用账号，默认即可
MYSQL_PASSWORD=<设置 scenic 用户密码>  # 必须与下方 DB_PASSWORD 一致
MYSQL_PORT=3306                      # 宿主机映射端口

# ===== 后端（prod profile 读取）=====
SPRING_PROFILES_ACTIVE=prod          # 保持 prod，Flyway 才会自动建表灌数据
DB_URL=jdbc:mysql://mysql:3306/scenic_guide?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
                                     # 注意主机名是服务名 mysql，不是 localhost
DB_USERNAME=scenic                   # 与 MYSQL_USER 一致
DB_PASSWORD=<与 MYSQL_PASSWORD 相同>
JWT_SECRET=<至少 32 字节的随机字符串>  # 必填，HS256 签名密钥，勿用示例值
SERVER_PORT=8080
BACKEND_PORT=8080
FLYWAY_ENABLED=true                  # 保持 true

# ===== 前端 / Nginx =====
VITE_API_BASE_URL=/api               # 保持 /api，由 Nginx 反代到后端
NGINX_PORT=80                        # 统一入口端口，若 80 被占用改成 8081 等
```

> **三个坑**：① `DB_PASSWORD` 必须和 `MYSQL_PASSWORD` 完全一致，否则后端连不上库；② `DB_URL` 里主机名必须是 `mysql`（Compose 服务名），写 `localhost` 会连到容器自己；③ `JWT_SECRET` 少于 32 字节后端启动直接失败。

### 5.2 第二步：一键启动

```bash
cd scenic-guide-ai
docker compose up -d --build       # 首次或改过代码后加 --build；之后可省略
```

首次构建需下载 Maven 依赖与 npm 包，约 3~8 分钟，耐心等待。查看状态：

```bash
docker compose ps                  # 4 个服务应全部 Up
docker compose logs -f backend     # 看后端日志；Ctrl+C 退出日志不停止服务
```

**判断启动成功**：后端日志出现 `Started ScenicGuideApplication`，且健康检查返回 `{"status":"UP"}`：

```bash
curl http://localhost:8080/actuator/health
```

### 5.3 第三步：访问

| 服务 | 地址 | 说明 |
| --- | --- | --- |
| **系统入口（Nginx）** | http://localhost:8081 | 前端与 API 都走它（端口见 `.env` 的 `NGINX_PORT`） |
| 后端 API | http://localhost:8080/api/... | 直连后端，调试用 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html | 接口文档 |
| 健康检查 | http://localhost:8080/actuator/health | 返回 `{"status":"UP"}` 即正常 |
| MySQL | localhost:13306 | 用 root / 上面设的密码连接（端口见 `MYSQL_PORT`） |

> 端口以 `.env` 为准，`docker compose config` 可查看最终映射。

### 5.4 演示账号

| 角色 | 账号 | 密码 | 登录后跳转 |
| --- | --- | --- | --- |
| 游客 | `visitor01` / `visitor02` | `123456` | `/home` 首页 → 路线 / 导览 / 对话 |
| 管理员 | `admin` | `123456` | 管理后台（知识库 / 路线配置 / 欢迎语 / 统计） |
| 运营员 | `operator01` | `123456` | 同管理员 |

> 种子账号密码均为演示用 BCrypt 哈希，正式环境必须更换。

### 5.5 常用运维命令

```bash
docker compose logs -f backend          # 实时看后端日志
docker compose logs -f mysql            # 看数据库日志
docker compose restart backend          # 重启单个服务
docker compose down                     # 停止并移除容器（保留 mysql-data 数据卷）
docker compose down -v                  # 停止并删除数据卷 → 下次启动重新建表灌种子
docker compose exec mysql mysql -uroot -p  # 进 MySQL 命令行（密码为 MYSQL_ROOT_PASSWORD）
```

> **重置演示数据**：执行 `docker compose down -v` 再 `docker compose up -d`，Flyway 会重新建表并灌入初始种子。注意 `-v` 会删除所有业务数据，仅演示环境使用。

### 5.6 Docker 模式下的大模型

`docker-compose.yml` 未透传 `LLM_*` 变量，后端使用 `application.yml` 默认值：`provider=local`、`base-url=http://localhost:11434`。在容器内 `localhost` 指向容器自身，因此：

- **FAQ 命中不受影响**，直接返回知识库答案，不调用模型；
- 未命中 FAQ 的问答会走 8 秒超时后降级兜底，响应略慢但不报错。

若要让 Docker 部署接真实模型，二选一：

1. **云端模式（最简单，无需容器网络配置）**：在 `docker-compose.yml` 的 `backend.environment` 下增加（以 DeepSeek V4.1 Flash 为例，智谱把后两行换成 `https://open.bigmodel.cn/api/paas/v4` + `glm-5.3-flash`）：
   ```yaml
   LLM_PROVIDER: cloud
   LLM_CLOUD_BASE_URL: https://api.deepseek.com
   LLM_CLOUD_API_KEY: ${LLM_CLOUD_API_KEY}
   LLM_CLOUD_MODEL: deepseek-flash
   LLM_TIMEOUT_SECONDS: 20
   ```
   并在 `.env` 填 `LLM_CLOUD_API_KEY`，重启 `docker compose up -d --build`。

2. **本地 Ollama 模式**：需让容器访问宿主机 Ollama（Windows/macOS Docker Desktop 用 `host.docker.internal:11434`），同样在 `backend.environment` 增加 `LLM_OLLAMA_BASE_URL`，并确认 Ollama 允许外部访问。

---

## 6. 本地开发启动

> 适合边改代码边调试。此模式下 dev profile 的 Flyway **关闭**，数据库需按 6.2 手动初始化一次；前端 Vite dev server 自带热更新，接口请求由 Vite 代理转发到后端。

### 6.1 第一步：启动 MySQL

本机免安装版 MySQL 由计划任务 `MySQL80` 托管，未运行时手动拉起（Windows PowerShell）：

```powershell
Start-ScheduledTask -TaskName MySQL80
```

或运行 MySQL 目录下的 `start-mysql.bat`；Linux/macOS 用系统服务命令（如 `sudo systemctl start mysql`）。验证连通：

```bash
mysql -u root -p -e "SELECT VERSION();"
```

### 6.2 第二步：建库并初始化数据

```bash
# 建库（若不存在）—— 注意是 sga_v2_check，不是 v1 的 scenic_guide
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS sga_v2_check DEFAULT CHARSET utf8mb4;"

# 建表（12 张）
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261127001__create_all_tables.sql

# 灌种子（62 条，含演示账号）
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261127001__seed_all.sql

# 增量迁移（需按编号顺序执行）
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261202001__conversation_archive.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261202002__welcome_page_config.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261203001__replace_seed_data_wutongshan.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261207001__guide_core.sql   # v2 导览 9 张表
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261207002__guide_seed.sql        # 68 节点 / 48 路段 / 71 条讲解
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261207003__checkin_log.sql   # 打卡日志
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261207004__guide_notes.sql        # 核心 20 节点深度档补档
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261208001__welcome_text.sql        # 欢迎语去掉 v1「青岚山」

# 验证（应为 22 张表，poi 68 行）
mysql -u root -p sga_v2_check -e "SHOW TABLES; SELECT COUNT(*) FROM poi;"
```

> 迁移脚本要按顺序执行：先建表再灌数据，最后执行增量迁移。若提示表已存在，说明库已初始化过，可跳过对应脚本。
> Windows 命令行客户端默认可能使用 GBK，导入含中文的脚本务必带 `--default-character-set=utf8mb4`，否则会报 `Incorrect string value` 或写入乱码。

### 6.3 第三步：启动后端

在项目根目录执行（`<你的MySQL密码>` 换成实际的 root 密码）：

```bash
cd backend
DB_URL="jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai" \
DB_USERNAME=root DB_PASSWORD='<你的MySQL密码>' \
JWT_SECRET='0123456789abcdef0123456789abcdef' SERVER_PORT=8080 \
mvn spring-boot:run
```

Windows PowerShell 设置环境变量的方式：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<你的MySQL密码>"
$env:JWT_SECRET = "0123456789abcdef0123456789abcdef"
cd backend
mvn spring-boot:run
```

看到 `Started ScenicGuideApplication` 即成功。验证：

```bash
curl http://localhost:8080/actuator/health    # {"status":"UP"}
curl http://localhost:8080/api/chat/welcome   # 返回欢迎语 JSON
```

> `JWT_SECRET` 至少 32 字节；dev 无 Flyway，连错库（如 v1 的 `scenic_guide`）会在访问导览接口时报「表不存在」。

### 6.4 第四步：启动前端

**另开一个终端**（后端保持运行）：

```bash
cd frontend
npm ci                  # 按 package-lock.json 安装依赖，首次约 1~2 分钟
npm run dev             # Vite 开发服务器，默认 5173 端口
```

浏览器打开 **http://localhost:5173/**，未登录先跳登录页；登录后落地 `/home` 首页。
内容页（首页 / 路线 / 节点讲解）本可免登录浏览，未登录时直接访问 `/home` 也可读。
前端请求经 Vite 代理（见 `vite.config.ts`）转发到 `http://localhost:8080`，无需手动改 baseURL。

### 6.5 本地接大模型（可选）

默认 `LLM_PROVIDER=local` 但本机未装 Ollama 时，问答走降级兜底。要让生成式回答接真实模型，二选一：

**方式一：本地 Ollama**

```bash
# 安装后拉模型（约 2GB，CPU 可跑）
ollama pull qwen2.5:3b-instruct
ollama serve            # 保持运行，默认监听 11434
```

无需改代码，后端默认就是 `local` 模式 + `http://localhost:11434`。

**方式二：云端 API（OpenAI 兼容）**

启动后端时设置环境变量：

```bash
LLM_PROVIDER=cloud \
LLM_CLOUD_BASE_URL=https://api.deepseek.com \
LLM_CLOUD_API_KEY=<你的密钥> \
LLM_CLOUD_MODEL=deepseek-flash \
LLM_TIMEOUT_SECONDS=20 \
DB_URL="jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai" \
DB_PASSWORD=<你的MySQL密码> \
mvn spring-boot:run
```

> 模型对照：DeepSeek V4.1 Flash → `https://api.deepseek.com` + `deepseek-flash`；智谱 GLM-5.3-Flash → `https://open.bigmodel.cn/api/paas/v4` + `glm-5.3-flash`。两家均为 OpenAI 兼容协议，换三行即切换。

> 密钥只走环境变量，绝不写进 `application.yml` 或提交到仓库。切换模式无需改代码，重启后端即可生效。

### 6.6 本地开发地址汇总

| 服务 | 地址 |
| --- | --- |
| 前端（Vite） | http://localhost:5173 |
| 后端 API | http://localhost:8080/api/... |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| 健康检查 | http://localhost:8080/actuator/health |
| MySQL | localhost:3306 |

### 6.7 本地模式常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 后端启动报数据库连接失败 | MySQL 未启动，或 `DB_PASSWORD` 未传/与 root 密码不符；先跑 6.1 验证连通 |
| 报 `Access denied for user 'root'@'localhost'` | 密码不对，用 `DB_PASSWORD` 环境变量覆盖 |
| 前端页面能开但接口 500 / 无数据 | 数据库没初始化，回到 6.2 执行建表 + 种子脚本 |
| 前端接口报 401 | 未登录或 token 过期，重新登录；Swagger 调试点右上角 Authorize 填 Bearer token |
| 问答一直返回兜底文案 | 未装 Ollama 且未配云端，属预期行为；按 6.5 接模型 |
| 导览接口报 `Table 'poi' doesn't exist` | 连到了 v1 库 `scenic_guide`，改用 `sga_v2_check` |
| 方案全灰并给封闭原因 | 管理端改过实时状态没改回 `NORMAL`，到 `/admin/realtime` 恢复 |
| 刷新后首页停在中部 | 老版本布局 bug，已修（`.app.has-nav` 固定视口高度）；强制刷新即可 |
| 端口被占用 | 8080/5173 被其他程序占用，关掉占用进程；后端可用 `SERVER_PORT` 环境变量改端口，前端改 `vite.config.ts` 的 `server.port` |

---

### 6.8 导览主链路怎么用（v2.0）

起好前后端后，用游客账号走进导览：

| 步骤 | 页面 | 说明 |
| --- | --- | --- |
| 0 | `/home` 首页 | 景区概况 + 三条主路线 + 必看 8 处 + 实用信息；**不强制做任何选择**，在家也能读完 |
| 1 | `/start` 入口选择 | 8 个入口，官方 5 个在前；**不需要任何定位授权** |
| 2 | `/start/plans` 方案 | 登顶·大梧桐 / 半程·好汉坡广场折返；不可达方案置灰并给原因 |
| 3 | `/guide/:tripId` 行进页 | 四个数字（已走 / 用时 / 步数 / 剩余）+ 节点条 + 提示条；打卡推进，剩余只减不增 |
| 4 | 节点卡 / `/spot/:id` | 一句话 → 一段话 → 深度 三档切换；`/spot/:id` 不依赖行程，首页「必看」直接进 |
| 5 | `/guide/:tripId/change` 变更确认 | 先看差异摘要与双轨路线，确认后才落库；原计划永久保留可恢复 |
| 6 | `/guide/:tripId/summary` 成绩单 | 未到顶也结算并标注「未完成」；剖面图实心=打卡过、空心=路过未进 |
| 7 | `/guide/:tripId/share` 分享卡 | canvas 导出 1280×1560 PNG，不含坐标 |
| 8 | `/trips` 我的行程 | 版本链、恢复计划、下次清单 |

导航：手机端底部四 Tab（首页 / 路线 / 对话 / 我的），桌面端左侧栏（探索首页 / 路线 / 对话 / 我的行程 / 账号设置，
下挂历史会话列表）；对话是独立页，手机端点左上角「历史对话」抽屉看会话，桌面端直接看左栏。

管理端在侧栏「节点与路段」「实时状态」：改 `closed` 或新增 `CLOSURE` 后，前台 1 分钟内生效
（写入即失效图缓存）。改完记得把测试用的封闭状态改回 `NORMAL`。

演示话术与 7 步脚本见 `doc/v2.0/演示脚本.md`。

## 7. 接口与数据约定

- 全组先维护仓库根目录 `api.yaml`，字段、类型、错误码、分页格式统一。
- 契约变更流程：改契约文件 → 群里通知 → 双端同步改 → 同一 PR 合并。
- 禁止 AI 自由发挥字段名；生成接口代码时必须贴契约片段。
- 统一返回体：`Result<T>`；分页：`PageResult<T>`；错误码：`ErrorCode` 枚举。
- 迁移文件命名：`V<日期><序号>__<说明>.sql`，只允许新增，禁止修改历史脚本。
- 种子数据脚本独立维护，保证一键初始化可复现。
- 知识库切片表 `kb_chunk` 必须保留来源字段，回答时标注来源片段。
- 删除文档后，检索结果不得再命中该文档切片。

---

## 8. 模块开发约定

> 以下是各模块共用的分层约定；v2 导览模块（`modules/guide/` + `views/guide/`）也遵循同一套，只是不挂 FAQ 那套列表/弹窗模板。

### 8.1 后端分层

包路径：`com.scenic.guide.modules.<模块>/`，调用方向 `controller → service → mapper`。

| 层 | 位置 | 约定 |
| --- | --- | --- |
| entity | `entity/<表>.java` | `@TableName` + `@TableId(type=AUTO)`，驼峰字段映射下划线列 |
| mapper | `mapper/<表>Mapper.java` | 继承 `BaseMapper<T>`，由 `@MapperScan` 统一扫描 |
| dto | `dto/<X>SaveRequest.java`、`dto/<X>Item.java` | 字段与 `api.yaml` 一致，请求用 `@NotBlank` 校验 |
| service | `service/<X>Service.java` | 分页 `Page` + `selectPage`，返回 `PageResult<T>` |
| controller | `controller/<X>Controller.java` | `@RequestMapping` 对齐 `api.yaml` 路径，返回 `Result<T>` |

示例：FAQ 见 `backend/src/main/java/com/scenic/guide/modules/knowledge/`（entity/Faq、mapper/FaqMapper、dto/FaqSaveRequest、dto/FaqItem、service/FaqService、controller/FaqController）。

### 8.2 前端

| 文件 | 约定 |
| --- | --- |
| `api/<模块>.ts` | 接口封装，路径省略 `/api` 前缀，复用 `request` 实例 |
| `views/<模块>/<X>List.vue` | 复用 `TablePage`（分页列表 + 搜索栏）+ `FormDialog`（增改弹窗） |
| `common/routes.ts` | 路由片段里把占位组件替换为真实页面（如 `admin-faqs` → `FaqList`） |

示例：FAQ 见 `frontend/src/api/knowledge.ts` + `frontend/src/views/knowledge/FaqList.vue`。

### 8.3 关键约定

- 鉴权：接口默认受 `SecurityConfig` 保护；后台接口路径（`/api/admin/**`、`/api/knowledge/**`）需 `ADMIN`/`OPERATOR` 角色，其余登录即可。
- 分页：入参 `current`/`size`（从 1 开始），返回 `PageResult`（`records`/`total`/`current`/`size`）。
- 错误：业务异常抛 `BusinessException(ErrorCode, msg)`，由全局处理器统一转 `Result`。
- 字段：一律以 `api.yaml` 为准，禁止另起别名；前端类型镜像契约 schema。

### 8.4 响应式与桌面布局

| 项 | 约定 |
| --- | --- |
| 断点 | 视口宽度 **960px**（不按 UA 嗅探，平板横屏 / 缩放 / 外接屏都正确）；以下为手机布局，以上为桌面布局 |
| 手机端 | 单列全屏，导航入口在页面内（顶栏返回、历史抽屉、页面内 Tab），与阶段一一致 |
| 桌面端 | 整屏应用外壳：左侧 `common/DesktopSidebar.vue` 常驻导航 + 右侧内容列限宽居中 |
| 样式文件 | `styles/desktop.css` 除侧栏基线 `display:none` 外，全部规则包在 `@media (min-width: 960px)`，手机端零影响 |
| 对话页 | 会话列表由桌面侧栏承担（手机端仍为抽屉）；侧栏用 `?c=<id>` 打开会话，`ChatView` 监听 query 加载，刷新可回原会话 |
| 状态同步 | 会话新增/改名/归档/删除后，`stores/app.ts` 的 `conversationsTick` 通知侧栏刷新；`newChatTick` 触发「新建对话」 |
| 引导页 | 登录、账号登录、欢迎页是全屏引导，不显示侧栏（`App.vue` 按路由名排除） |
| 顶栏 | 桌面端隐藏各页「返回 / 退出」按钮（导航在侧栏），对话页标题为「对话」 |
| 侧栏折叠 | 品牌行右端箭头切换展开 / 64px 图标条，状态存 `sidebar-collapsed`，grid 列宽同步 |

## 9. v2.0 数据与接口补充说明

### 9.1 新增数据表（10 张）

| 表 | 作用 | 关键约束 |
| --- | --- | --- |
| `poi` | 68 个节点（入口 / 枢纽 / 山峰 / 路段 / 设施…） | `node_code` 唯一；`elev_m` 可为空（43 个缺高程，不插值） |
| `edge` | 48 条有向路段 | 权重 `duration_min`；`closed` / `seasonal` / `bidirectional` |
| `poi_note` | 三档讲解（level 1/2/3） | `source` 非空；缺档不落行，读取时补「暂未收录」 |
| `trip` | 一次行程 | `state` ACTIVE / FINISHED；`change_count`、`decision_count` |
| `plan` | 行程的计划版本 | `version` 递增；旧版转 `SUPERSEDED`，不删除 |
| `plan_leg` | 计划的逐段明细 | 快照当时的 `distance_m` / `duration_min` / `ascent_m` |
| `progress` | 行进状态（一计划一条） | `checked_codes`、`walked_m` 只增不减、`steps_source` |
| `checkin_log` | 打卡日志 | 成绩单「计划 vs 实际」逐段用时的唯一来源 |
| `realtime_status` | 实时封闭 / 风险 | `target_type` POI / EDGE / TRAIL；`effective_from/to` |
| `visit_wishlist` | 下次清单 | 游客 + 节点唯一（幂等加入） |

### 9.2 迁移脚本顺序（v2 部分）

```
V20261203001__replace_seed_data_wutongshan.sql    # v1 数据换成梧桐山口径
V20261207001__guide_core.sql                      # 建导览 9 张表
V20261207002__guide_seed.sql                      # 68 节点 / 48 路段 / 71 条讲解
V20261207003__checkin_log.sql                     # 打卡日志表
V20261207004__guide_notes.sql                     # 核心 20 节点深度档补档
V20261208001__welcome_text.sql                     # 欢迎语修正
```

生产（prod profile）走 Flyway，对应文件为 `backend/src/main/resources/db/migration/V1–V10`，启动自动执行；
dev profile 关闭 Flyway，需按上表手工导入（见 §6.2）。

### 9.3 测试与验收

```bash
cd backend  && mvn -B test        # 205 条
cd frontend && npm run test       # 33 条 vitest
cd frontend && npm run typecheck && npm run lint
```

十项验收（07 §10）逐条结论见 `doc/09-测试/v2-测试报告.md`，用例步骤见 `doc/09-测试/v2-验收用例.md`。
