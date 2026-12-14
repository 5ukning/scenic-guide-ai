# Scenic-Guide-AI（梧桐山智能导览系统）v2.0.0

> **总览**
> - **v2.0 在线演示**：http://120.76.57.143 （Docker 部署，大模型走云端智谱 API）
> - **演示账号**（密码均为 `123456`）：管理员 `admin`、`operator01`；游客 `visitor01`、`visitor02`
> - **团队成员合作情况**：<a href="https://task-assignee-summary.app.workbuddy.host/?sharecode=Y4UBZZTL2A" target="_blank" rel="noopener">点击查看</a>

## 1. 项目功能（产品视角）

**一句话定位**：先让人在家看懂这座山，再陪人走完这条路。

梧桐山智能导览系统面向计划爬梧桐山的游客。它把「去之前做功课」和「进山之后怎么走」两件事连成一条完整体验：首页把景区概况、三条主路线、必看 8 处和实用信息一次讲清；真正上山后，从选入口、定方案，到逐段打卡、剩余里程、临时变更、成绩单和分享卡，全程有引导。对话随时可问，但只回答问题、不替用户做决定。

产品坚持两条原则：

- **不依赖定位授权**：靠入口锚定 + 节点打卡 + 后端图计算推进行程，没有 GPS 也能用；
- **内容页免登录**：首页、路线库、节点讲解公开可读，只有「开始行程 / 我的」才需要账号。

### 按角色看功能

| 角色 | 能做什么 |
| --- | --- |
| 游客（免登录） | 看首页景区概况、三条主路线、必看 8 处、实用信息；读节点三档讲解；问一句 |
| 游客（登录后） | 入口锚定 → 方案选择 → 行进打卡 → 变更确认 → 成绩单 → 分享卡；查看/恢复我的行程；收藏下次想去 |
| 景区管理员 / 运营员 | 知识库维护、FAQ 管理、路线配置、欢迎语配置、节点/路段维护、实时封闭录入、运营统计 |

### 核心体验：一条完整的导览动线

1. **在家看懂**（`/home`、`/route`、`/spot/:id`）：景区概况、三条主路线、必看节点；节点讲解分「一句话 / 一段话 / 深度」三档，可独立阅读，不依赖行程；
2. **进山引导**（`/start` → `/start/plans` → `/guide/:tripId`）：选 8 个入口之一，生成登顶或折返方案，不可达方案置灰并给出原因，行进页实时显示已走/用时/步数/剩余；
3. **变更与结算**（`/guide/:tripId/change` → `/summary` → `/share`）：变更先看差异预览、确认后才落库，原计划永久保留可恢复；未到顶也结算并标注；成绩单可导出分享图；
4. **随时可问**（`/chat`）：带行程上下文时能答「现在还剩多远」，但只答不代办。

---

## 2. 相比 v1.0 的变化

v1.0 是「问答客服」，路线推荐只是配角；v2.0 把重心彻底转到「进山之后的导览」，对话降为副功能，并补上了一整套走山所需的数据、接口与页面。

| 变化维度 | v1.0 | v2.0 |
| --- | --- | --- |
| 产品定位 | 问答客服（路线推荐是配角） | **进山之后的导览**：路线引导为主链路，对话降为副功能 |
| 是否依赖定位 | — | **完全不依赖**：入口锚定 + 节点打卡 + 图计算，无 GPS 也能用 |
| 数据模型 | 12 张表（FAQ / 文档 / 会话 / 统计） | 新增 10 张：`poi` `edge` `poi_note` `trip` `plan` `plan_leg` `progress` `checkin_log` `realtime_status` `visit_wishlist` |
| 种子数据 | 通用 FAQ | **梧桐山实景**：68 个节点 / 48 条路段，核心 20 节点三档讲解齐全 |
| 接口 | 40 个 operation | 79 个，新增/改造 38 个（明细见 `doc/v2.0/接口索引.md`） |
| 页面 | 问答、知识库、统计 | 新增首页（内容展示）、路线库、节点讲解、入口选择、方案、行进页、变更确认、成绩单、分享卡、我的行程，以及节点/路段/实时状态维护 |
| 导航 | 页内 Tab | 手机底部四 Tab（首页/路线/对话/我的）；PC 左侧栏（可折叠成图标条）+ 历史会话 |
| 登录 | 全站要求登录 | 内容页免登录可读，仅「开始行程 / 我的」需要账号 |
| 质量 | 手工验证 | 后端单测 + 前端 vitest + 十项验收 10/10（见 `doc/09-测试/`） |

v2.0 的需求、设计、接口、演示与校核材料集中在 `doc/v2.0/`；实际运行截图在 `doc/v2.0/界面原型/`（手机 6 张 + 桌面 4 张为最终 UI，行进链路 6 张为早期视觉演示）。v1 的历史材料归档在 `doc/v1.0归档/`，不作为 v2 口径。

---

## 3. 技术栈

> 版本写到大版本；精确版本由 `backend/pom.xml`、`frontend/package-lock.json` 和 Docker 镜像标签锁定。当前项目版本 `v2.0.0`。

| 项 | 选型与版本 |
| --- | --- |
| 后端框架 / 运行环境 | Spring Boot 3.3.5 + JDK 17 + Maven 3.9 |
| 前端框架 / 运行环境 | Vue 3.5 + Vite 7 + TypeScript 5.8 + Node 24 LTS |
| UI 组件库 | Element Plus 2 + ECharts 6 |
| 数据库 | MySQL 8.0（使用 `ngram` 中文全文索引） |
| 检索方案 | 本地关键词检索：MySQL `FULLTEXT` + `ngram` 分词 |
| 大模型 | 双模式：云端 API（智谱 GLM / DeepSeek 等 OpenAI 兼容端点）或本地 Ollama（`qwen2.5:3b-instruct`），`LLM_PROVIDER` 环境变量切换 |
| ORM | MyBatis-Plus 3.5 |
| 数据库迁移 | Flyway 10（prod 自动迁移；dev 关闭） |
| 鉴权 | Spring Security 6 + JWT（jjwt 0.12） |
| 返回格式 | `Result<T>` + `ErrorCode` 枚举 + `PageResult<T>` |
| 接口文档 | springdoc-openapi 2（Swagger UI） |
| 文档解析 | Apache Tika 2 |
| 测试 | 后端 JUnit 5 + Mockito；前端 Vitest 3 |
| 导览算法 | Dijkstra，权重为 `edge.duration_min`（步行分钟），60s 图快照缓存，写入即失效 |
| 部署 | Docker + Docker Compose + Nginx |
| 代码规范 | 前端 ESLint + Prettier；后端 Spotless；pre-commit |

---

## 4. 各目录和文件解释

目标是：**想知道「去哪找/改什么」，看这一节就够**。先看顶层地图，再看两端的细分，最后用「按需求定位」表直接跳转。

### 4.1 顶层目录地图

```text
scenic-guide-ai/
├── backend/           Spring Boot 后端（Java 源码 + 配置 + Dockerfile）
├── frontend/          Vue 3 前端（页面/组件 + 接口封装 + 配置 + Dockerfile）
├── doc/               全部文档：v2.0/（现行）+ 09-测试/（v2）+ v1.0归档/（历史），详见 4.4
├── sql/               dev 手工初始化脚本：migration(建表) + seed(数据)
├── deploy/            部署用环境变量模板 + 启动脚本
├── .workflow/         CI 配置（ci.yml）
├── api.yaml           接口契约（OpenAPI 3.0，79 个 operation，全组唯一来源）
├── docker-compose.yml 一键部署编排（mysql / backend / frontend / nginx）
├── nginx.conf         统一网关：/api → 后端，/ → 前端
├── .env.example       环境变量模板（复制为 .env 使用，.env 不入库）
├── Dockerfile 说明    后端在 backend/Dockerfile，前端在 frontend/Dockerfile
├── mise.toml          开发工具版本声明
└── README.md          本文件
```

### 4.2 后端 `backend/`

包根路径 `backend/src/main/java/com/scenic/guide/`。业务按模块**纵切**，每个模块内部统一 `controller → service → mapper`，实体/`dto` 就近放。

| 路径 | 放什么 |
| --- | --- |
| `ScenicGuideApplication.java` | Spring Boot 启动类 |
| `common/` | `Result` / `PageResult` / `ErrorCode` / `BusinessException` / `GlobalExceptionHandler` |
| `config/` | `MybatisPlusConfig`、`SecurityConfig`（接口鉴权规则在这里） |
| `security/` | `JwtUtil`、`JwtAuthenticationFilter`（JWT 签发与校验） |
| `modules/knowledge/` | M1 知识库：文档上传解析（`TextExtractor`）、切片、FAQ（`Document*`、`Faq*`） |
| `modules/chat/` | M2 问答：`ChatService`、`ConversationService`；`service/llm/` 下是大模型双模式实现（`LlmGateway`、`CloudLlmClient`、`OllamaLlmClient`、`LlmProperties`） |
| `modules/route/` | 「三条主路线」内容展示（`Route*`、`RouteSpot`） |
| `modules/guide/` | **v2 导览核心**：`Poi` / `Edge` / `Plan` / `Trip` / `Progress` / 各种 `Summary`、`Decision`、`Split`；`GraphService` 是 Dijkstra 图计算；`GuideChatContextService` 给问答供行程上下文 |
| `modules/stats/` | 运营统计与反馈（`Stats*`、`Feedback*`） |
| `modules/admin/` | 后台：登录鉴权、账号、欢迎语/系统配置、文档权限（`Auth*`、`Account*`、`Config*`） |

配置文件在 `backend/src/main/resources/`：

| 文件 | 作用 |
| --- | --- |
| `application.yml` | 公共配置：`server.port`、Jackson 时区、`llm.*` 大模型开关（见 §5.1 接模型） |
| `application-dev.yml` | 本地开发：数据源指向 `sga_v2_check`，**关闭 Flyway**，表和数据靠 `sql/` 手工导入 |
| `application-prod.yml` | 生产：数据源全走环境变量，**开启 Flyway** |
| `db/migration/V1…V10__*.sql` | prod 的 Flyway 迁移链（V5 换梧桐山种子 → V6 建导览表 → V7 灌数据 → V8 打卡日志 → V9 讲解补档 → V10 欢迎语） |

测试在 `backend/src/test/java/com/scenic/guide/`，按模块同构组织；`backend/src/test/resources/` 放测试资源。

> 新增一个后端接口的标准动作：在 `modules/<模块>/controller` 加 Controller + 在 `service` 加 Service + 在 `dto` 加请求/响应对象 + **同步修改根目录 `api.yaml`**。加表则 dev 写 `sql/migration/`、prod 写 `resources/db/migration/`（只新增、按日期编号递增，不改历史脚本）。

### 4.3 前端 `frontend/`

源码在 `frontend/src/`。

| 路径 | 放什么 |
| --- | --- |
| `main.ts` / `App.vue` | 应用入口与外壳（按路由名决定显示侧栏还是全屏引导） |
| `router/index.ts` | **路由总表**：每个 URL 对应哪个页面组件，改跳转/加页面先看这里 |
| `api/*.ts` | 各模块接口封装（`request.ts` 是 axios 实例，路径省略 `/api` 前缀） |
| `stores/` | Pinia 状态：`app.ts`（会话等全局）、`trip.ts`（当前行程） |
| `common/` | 复用组件与工具：`DesktopSidebar.vue`、`MobileTabBar.vue`、`TablePage.vue`、`FormDialog.vue`、`SearchBar.vue`、`permission.ts`（角色守卫）、`routes.ts`（角色常量）、`trails.ts` 等 |
| `styles/` | `main.css`（手机基线）+ `desktop.css`（≥960px 桌面布局） |
| `views/home/` | 首页 `HomeView.vue`（景区概况 / 三条主路线 / 必看 8 处 / 实用信息） |
| `views/route/` | 路线列表 `RouteListView.vue`、路线详情 `RouteDetailView.vue` |
| `views/guide/` | **v2 导览主链路页面**（见下方映射）；`components/` 放行进页复用组件（节点卡、双轨路线条、决策卡、帮助面板、实时横幅、对话面板） |
| `views/chat/` | 独立对话页 `ChatView.vue` |
| `views/admin/` | 管理后台各页（知识库 Kb*、路线配置、欢迎语配置、节点/路段维护、实时状态、运营统计） |
| `views/LoginView.vue` 等 | 登录 `LoginView`、账号登录 `AccountView`、账号设置 `SettingsView`、欢迎页 `WelcomeView` |
| `tests/` | Vitest 测试 |
| `env.d.ts` | 环境变量类型声明 |

**路由 → 页面文件速查**（改哪个页面，直接按下表找文件）：

| 路由 | 页面 | 文件 |
| --- | --- | --- |
| `/home` | 首页 | `views/home/HomeView.vue` |
| `/route` `/route/:id` | 路线列表 / 详情 | `views/route/RouteListView.vue`、`RouteDetailView.vue` |
| `/spot/:id` | 节点讲解 | `views/guide/SpotDetailView.vue` |
| `/start` | 入口选择 | `views/guide/EntrySelectView.vue` |
| `/start/plans` | 方案选择 | `views/guide/PlanSelectView.vue` |
| `/guide/:tripId` | 行进引导 | `views/guide/GuideView.vue`（+ `views/guide/components/`） |
| `/guide/:tripId/change` | 变更确认 | `views/guide/ChangeConfirmView.vue` |
| `/guide/:tripId/summary` | 成绩单 | `views/guide/SummaryView.vue` |
| `/guide/:tripId/share` | 分享卡 | `views/guide/ShareCardView.vue` |
| `/trips` | 我的行程 | `views/guide/TripHistoryView.vue` |
| `/chat` | 对话 | `views/chat/ChatView.vue` |
| `/login` `/account` `/settings` | 登录 / 账号登录 / 账号设置 | `views/LoginView.vue`、`AccountView.vue`、`SettingsView.vue` |
| `/admin/*` | 管理后台各页 | `views/admin/*.vue` |

前端根目录关键配置：`package.json`（依赖与脚本）、`vite.config.ts`（开发服务器 5173、`/api` 代理）、`vitest.config.ts`、`tsconfig.json`、`eslint.config.js`、`.env.*`（`VITE_API_BASE_URL`、`VITE_PROXY_TARGET`）。

### 4.4 `doc/` 文档目录（务必分清 v1 与 v2）

`doc/` 下并存两代材料，**看之前先确认是哪一代**，否则容易被 v1 的旧口径带偏：

| 目录 | 版本 | 定位 |
| --- | --- | --- |
| `doc/v2.0/` | **v2 现行** | 梧桐山导览版的现行依据：需求、设计、接口增量、演示、校核、截图 |
| `doc/09-测试/` | **v2 现行** | v2 的验收用例、测试报告、Docker 冒烟记录 |
| `doc/v1.0归档/` | **v1 历史** | 旧「问答客服」版全套材料，按 `00–09` 编号归档，**仅供参考，不作 v2 依据** |

> ⚠️ 两个 `09-测试` 同名但不同代：顶层 `doc/09-测试/` 是 **v2** 的；`doc/v1.0归档/09-测试/` 是 **v1** 的。v1 的界面原型归档在 `doc/v1.0归档/v1.0原型图/`（见 4.4.4），描述的是另一座山、另一套产品形态，**不要作为 v2 依据引用**。

#### 4.4.1 `doc/v2.0/`（现行版，优先看）

| 文件 | 作用 |
| --- | --- |
| `需求摘要.md` | v2 要做什么：一句话定位、主链路（V-01→V-18）、必须守住的六条口径、明确不做的项、数据边界。上游是「梧桐山导览资料」 |
| `设计说明.md` | 为什么这样设计、踩过的坑、模块划分与关键类（`GraphService`、`TripService` 等）。**不写目录结构**——代码结构看源码 |
| `接口索引.md` | 只索引 v2 新增/改造的 **38 个**接口，按主链路顺序排。全量 **79 个**契约在根目录 `api.yaml` |
| `演示脚本.md` | 7 步约 12 分钟的演示动线，含前置账号、端口与每一步看点 |
| `讲解三档校核表.md` | 三档判定线（一句话 ≤30 字 / 一段话 80–120 字 / 深度 300 字+）、核心 20 节点名单、缺档不编的口径 |
| `界面原型/README.md` | 截图目录说明与拍摄口径（视口、账号、数据库、浏览器） |

`doc/v2.0/界面原型/` 是**实际运行截图**（非设计稿），分三组：

| 分组 | 张数 | 内容 | 说明 |
| --- | --- | --- | --- |
| `手机端/` | 6 | 首页 / 路线 / 入口选择 / 节点讲解 / 对话 / 我的 | 390×844，**最终 UI** |
| `桌面端/` | 4 | 首页 / 对话 / 侧栏展开 / 侧栏折叠 | 1440×900，**最终 UI** |
| `功能演示/` | 6 | 行进页 / 变更确认 / 成绩单 / 分享卡 / 入口选择 / 方案对比 | 早期视觉，业务逻辑与现版一致但配色略旧；**视觉规范以前两组为准** |

#### 4.4.2 `doc/09-测试/`（v2 验收与测试）

| 文件 | 作用 |
| --- | --- |
| `v2-验收用例.md` | 十项验收的可执行步骤 |
| `v2-测试报告.md` | 结论：十项验收 10/10、后端单测、前端 vitest、typecheck / eslint 结果 |
| `v2-Docker冒烟记录.md` | Docker 一键部署的静态校验与执行清单（本机因 WSL 被安全策略拦截，未实跑） |

#### 4.4.3 `doc/v1.0归档/`（v1 历史，按 `00–09` 编号）

| 子目录 | v1 时期的材料 |
| --- | --- |
| `00-题目要求/` | 原题要求、评分标准 |
| `01-需求/` | v1 需求文档（问答客服口径） |
| `02-概要设计/` | 概要设计说明书、非功能设计、技术栈说明 |
| `03-前端设计/` | 前端设计说明书、界面原型说明（可交互原型见 `v1.0原型图/`） |
| `03-协作/` | 开发任务文档、阶段三收尾报告、骨架冻结记录 |
| `04-后端设计/` | 后端设计说明书、功能设计说明书 |
| `05-接口设计/` | v1 接口约定说明 |
| `06-数据库设计/` | v1 库设计、模拟数据、`er-diagram.mmd` / `.svg` |
| `07-安全与权限设计/` | v1 安全与权限设计 |
| `08-部署与运行设计/` | v1 部署与运行设计、云服务器部署清单 |
| `09-测试/` | **v1** 测试计划与用例、测试报告 |
| `v1.0原型图/` | **v1 界面原型留档**（详见 4.4.4） |
| `01-旧版协作规范.md` | v1 协作规范 |

#### 4.4.4 `doc/v1.0归档/v1.0原型图/`（v1 界面原型，历史留档）

v1 的可交互原型与旧截图归档在这里，**属于 v1 产品形态，仅供历史参考，不要作为 v2 依据**；v2 现行界面截图在 `doc/v2.0/界面原型/`。

| 内容 | 说明 |
| --- | --- |
| `prototype.html` | v1 可交互界面原型（手机壳 + 页面跳转，单文件 HTML，浏览器直接打开） |
| `screens/` | 15 张 v1 旧截图：`01` 登录 → `02` 账号密码 → `03` 欢迎 → `04` 对话 → `05` 历史抽屉 → `06` 设置 → `07` 路线推荐 → `08` 路线详情 → `09` 管理员首页 → `10` 知识库 → `11` 文档编辑 → `12` 路线配置 → `13` 欢迎语配置 → `14` 运营统计 → `15` 会话记录 |

### 4.5 其他目录

| 路径 | 放什么 |
| --- | --- |
| `sql/migration/` | dev 建表与增量迁移脚本（按日期编号，顺序执行） |
| `sql/seed/` | dev 种子数据脚本（梧桐山节点/路段/讲解、演示账号） |
| `deploy/` | `env.docker` / `env.cloud` / `env.local` 三套环境变量模板、`start-backend.sh`（jar 部署）、`README.md`（上云与大模型切换说明） |
| `.workflow/ci.yml` | CI 流水线定义 |

### 4.6 按需求定位（速查）

| 我要…… | 去这里 |
| --- | --- |
| 改某个前端页面 | `frontend/src/router/index.ts` 查路由 → 4.3 表找 `views/` 对应 `.vue` |
| 加/改一个后端接口 | `backend/src/main/java/com/scenic/guide/modules/<模块>/` 的 controller/service/dto，并同步根目录 `api.yaml` |
| 改接口字段/错误码/分页契约 | 根目录 `api.yaml`（全组唯一来源，禁止另建副本） |
| 改数据库表结构 | dev：`sql/migration/`；prod：`backend/src/main/resources/db/migration/`（只新增，按日期递增） |
| 改种子数据（节点/路线/讲解/账号） | `sql/seed/`（dev）或 Flyway 的 seed 迁移（prod） |
| 改导览算路逻辑 / 图缓存 | `modules/guide/service/GraphService.java` |
| 改问答与大模型接入 | `modules/chat/`（`service/llm/`）+ `application.yml` 的 `llm.*` + `.env` |
| 改登录鉴权 / 角色权限 | 后端 `config/SecurityConfig.java`、`security/`；前端 `common/permission.ts`、`router/index.ts` 的 `meta.roles` |
| 改桌面/手机导航壳 | `frontend/src/common/DesktopSidebar.vue`、`MobileTabBar.vue`、`styles/desktop.css` |
| 改部署/端口/网关 | `docker-compose.yml`、`nginx.conf`、`deploy/`、两个 `Dockerfile`、`.env.example` |
| 找 v2 需求/设计/演示/讲解口径 | `doc/v2.0/*.md`（现行依据） |
| 找 v2 接口增量清单 | `doc/v2.0/接口索引.md`；全量契约看根目录 `api.yaml` |
| 找 v2 验收/测试结果 | `doc/09-测试/` |
| 找 v2 界面截图 | `doc/v2.0/界面原型/`（手机/桌面为最终 UI） |
| 找 v1 界面原型 / 旧截图 | `doc/v1.0归档/v1.0原型图/`（`prototype.html` + `screens/`，**不作 v2 依据**） |
| 找 v1 历史题目/旧设计 | `doc/v1.0归档/`（**不作 v2 依据**） |

---

## 5. 启动

提供两条路径：**快速启动（本地直跑，推荐开发/演示）**和 **Docker 部署（一键起全套，换机/上云用）**。

### 5.1 快速启动（本地直跑）

适合边改代码边调试：前端热更新、后端改完即重启，不需要 Docker。此模式用 dev profile，**Flyway 关闭**，数据库需按 5.1.2 手工初始化一次。

#### 5.1.1 环境准备

| 工具 | 版本要求 | 校验命令 |
| --- | --- | --- |
| JDK | 17 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Node | 22+（本机 22/24 均可） | `node -v` |
| MySQL | 8.0 | `mysql --version` |
| Ollama（可选） | 0.4+ | `ollama -v` |

> 库名用 **`sga_v2_check`**（v2 全量数据：68 节点 / 48 路段）。`scenic_guide` 是 v1 库，没有 `poi` 表，别连错。

#### 5.1.2 第一步：启动 MySQL 并初始化数据

启动本机 MySQL（Windows 由计划任务 `MySQL80` 托管）：

```powershell
Start-ScheduledTask -TaskName MySQL80
```

Linux/macOS 用 `sudo systemctl start mysql` 等系统命令。验证连通：`mysql -u root -p -e "SELECT VERSION();"`。

建库并按顺序导入脚本（根目录执行）：

```bash
# 建库（注意是 sga_v2_check，不是 v1 的 scenic_guide）
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS sga_v2_check DEFAULT CHARSET utf8mb4;"

# 建表 + 种子 + 增量迁移（必须按编号顺序）
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261127001__create_all_tables.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261127001__seed_all.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261202001__conversation_archive.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261202002__welcome_page_config.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261203001__replace_seed_data_wutongshan.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261207001__guide_core.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261207002__guide_seed.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/migration/V20261207003__checkin_log.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261207004__guide_notes.sql
mysql --default-character-set=utf8mb4 -u root -p sga_v2_check < sql/seed/V20261208001__welcome_text.sql

# 验证：应为 22 张表，poi 有 68 行
mysql -u root -p sga_v2_check -e "SHOW TABLES; SELECT COUNT(*) FROM poi;"
```

> Windows 命令行导入含中文的脚本务必带 `--default-character-set=utf8mb4`，否则会写入乱码或报 `Incorrect string value`。提示表已存在说明库已初始化过，可跳过对应脚本。

#### 5.1.3 第二步：启动后端

在项目根目录执行（`<你的MySQL密码>` 换成实际 root 密码）：

```bash
cd backend
DB_URL="jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai" \
DB_USERNAME=root DB_PASSWORD='<你的MySQL密码>' \
JWT_SECRET='0123456789abcdef0123456789abcdef' SERVER_PORT=8080 \
mvn spring-boot:run
```

Windows PowerShell：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/sga_v2_check?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<你的MySQL密码>"
$env:JWT_SECRET = "0123456789abcdef0123456789abcdef"
cd backend
mvn spring-boot:run
```

看到 `Started ScenicGuideApplication` 即成功，验证：

```bash
curl http://localhost:8080/actuator/health    # {"status":"UP"}
curl http://localhost:8080/api/chat/welcome   # 返回欢迎语 JSON
```

> `JWT_SECRET` 至少 32 字节；dev 无 Flyway，连错库（如 v1 的 `scenic_guide`）会在访问导览接口时报「表不存在」。

#### 5.1.4 第三步：启动前端

**另开一个终端**（后端保持运行）：

```bash
cd frontend
npm ci          # 按 package-lock.json 安装依赖，首次约 1~2 分钟
npm run dev     # Vite 开发服务器，默认 5173 端口
```

浏览器打开 **http://localhost:5173/**。前端请求经 Vite 代理（见 `vite.config.ts`）转发到 `http://localhost:8080`，无需手动改 baseURL。内容页（首页/路线/节点讲解）可免登录直接访问 `/home` 浏览。

#### 5.1.5 地址汇总

| 服务 | 地址 |
| --- | --- |
| 前端（Vite） | http://localhost:5173 |
| 后端 API | http://localhost:8080/api/... |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| 健康检查 | http://localhost:8080/actuator/health |
| MySQL | localhost:3306 |

#### 5.1.6 演示账号

密码均为 `123456`：游客 `visitor01` / `visitor02`（走导览主链路）；管理员 `admin`、运营员 `operator01`（管理后台）。

#### 5.1.7 可选：接真实大模型

默认 `LLM_PROVIDER=local`，未装 Ollama 时问答走知识库检索/兜底，不影响主链路。要接生成式回答，二选一：

```bash
# 方式一：本地 Ollama（默认就是 local 模式）
ollama pull qwen2.5:3b-instruct
ollama serve            # 保持运行，默认监听 11434
```

```bash
# 方式二：云端 API（OpenAI 兼容），启动后端时加环境变量
LLM_PROVIDER=cloud \
LLM_CLOUD_BASE_URL=https://api.deepseek.com \
LLM_CLOUD_API_KEY=<你的密钥> \
LLM_CLOUD_MODEL=deepseek-flash \
LLM_TIMEOUT_SECONDS=20 \
mvn spring-boot:run
```

> 模型对照：DeepSeek → `https://api.deepseek.com` + `deepseek-flash`；智谱 GLM → `https://open.bigmodel.cn/api/paas/v4` + `glm-5.3-flash`。密钥只走环境变量，不写入 `application.yml`、不提交仓库。

### 5.2 Docker 部署（一键起全套）

入口是仓库根目录 `docker-compose.yml`，编排 4 个服务：MySQL 8.0、后端、前端静态站点（`vite preview`）、Nginx 统一网关。prod profile 下 Flyway 自动执行 `V1`–`V10`，**无需手动初始化数据库**。

#### 5.2.1 第一步：准备 .env 文件

复制模板并填写真实值：

```bash
cp .env.example .env
```

`.env` 已被 `.gitignore` 忽略，不会提交，可放心填本地密码。关键项：

```dotenv
# MySQL（必填两项密码，二者要对应）
MYSQL_ROOT_PASSWORD=<设置 root 强密码>
MYSQL_DATABASE=scenic_guide
MYSQL_USER=scenic
MYSQL_PASSWORD=<设置 scenic 用户密码>
MYSQL_PORT=3306                      # 宿主机映射端口，占用时可改 13306

# 后端（prod profile 读取）
SPRING_PROFILES_ACTIVE=prod          # 保持 prod，Flyway 才会自动建表灌数据
DB_URL=jdbc:mysql://mysql:3306/scenic_guide?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
                                     # 主机名是服务名 mysql，不是 localhost
DB_USERNAME=scenic                   # 与 MYSQL_USER 一致
DB_PASSWORD=<与 MYSQL_PASSWORD 相同>
JWT_SECRET=<至少 32 字节的随机字符串>  # 必填，HS256 签名密钥
SERVER_PORT=8080
BACKEND_PORT=8080                    # 宿主机映射端口，占用时可改 18080
FLYWAY_ENABLED=true                  # 保持 true

# 前端 / Nginx
VITE_API_BASE_URL=/api               # 保持 /api，由 Nginx 反代到后端
NGINX_PORT=80                        # 统一入口端口，80 被占用可改 8081
```

> **三个坑**：① `DB_PASSWORD` 必须和 `MYSQL_PASSWORD` 完全一致；② `DB_URL` 主机名必须是 `mysql`（Compose 服务名），写 `localhost` 会连到容器自己；③ `JWT_SECRET` 少于 32 字节后端启动直接失败。

> 宿主机已占用默认端口时，把 `MYSQL_PORT` / `BACKEND_PORT` / `NGINX_PORT` 分别改成 `13306` / `18080` / `8081` 即可，容器内部端口不变。

#### 5.2.2 第二步：一键启动

```bash
cd scenic-guide-ai
docker compose up -d --build       # 首次或改过代码后加 --build；之后可省略
```

首次构建需下载 Maven 依赖与 npm 包。查看状态与日志：

```bash
docker compose ps                  # 4 个服务应全部 Up，mysql 为 healthy
docker compose logs -f backend     # 看到 Started ScenicGuideApplication 即成功；Ctrl+C 退出日志不停止服务
```

健康检查返回 `{"status":"UP"}` 即正常（端口按 `.env` 映射，默认后端 8080）：

```bash
curl http://localhost:8080/actuator/health
```

#### 5.2.3 第三步：访问

| 服务 | 地址 | 说明 |
| --- | --- | --- |
| **系统入口（Nginx）** | http://localhost:80 | 前端与 API 都走它（端口见 `.env` 的 `NGINX_PORT`） |
| 后端 API | http://localhost:8080/api/... | 直连后端，调试用（端口见 `BACKEND_PORT`） |
| Swagger UI | http://localhost:8080/swagger-ui/index.html | 接口文档 |
| 健康检查 | http://localhost:8080/actuator/health | 返回 `{"status":"UP"}` 即正常 |
| MySQL | localhost:3306 | 用 root / 上面设的密码连接（端口见 `MYSQL_PORT`） |

> 端口一律以 `.env` 为准，`docker compose config` 可查看最终映射。

#### 5.2.4 演示账号

密码均为 `123456`：游客 `visitor01` / `visitor02`；管理员 `admin`、运营员 `operator01`。种子账号密码是演示用 BCrypt 哈希，正式环境必须更换。

#### 5.2.5 常用运维命令

```bash
docker compose logs -f backend          # 实时看后端日志
docker compose restart backend          # 重启单个服务
docker compose down                     # 停止并移除容器（保留 mysql-data 数据卷）
docker compose down -v                  # 停止并删除数据卷 → 下次启动重新建表灌种子
docker compose exec mysql mysql -uroot -p  # 进 MySQL 命令行
```

> 重置演示数据：`docker compose down -v` 再 `docker compose up -d`，Flyway 会重新建表并灌入种子。`-v` 会清空所有业务数据，仅演示环境使用。改了 `.env` 后用 `docker compose up -d` 重建生效（`restart` 不会重新读取环境变量）。

#### 5.2.6 Docker 模式下的大模型

`docker-compose.yml` 已透传 `LLM_*` 变量，默认 `provider=local`、`base-url=http://localhost:11434`。在容器内 `localhost` 指向容器自身，因此：

- FAQ 命中不受影响，直接返回知识库答案；
- 未命中 FAQ 的问答会走超时降级兜底，响应略慢但不报错。

接真实模型二选一（改 `.env` 后 `docker compose up -d --build` 重启生效，无需改代码）：

```dotenv
# 云端模式（最简单）
LLM_PROVIDER=cloud
LLM_CLOUD_BASE_URL=https://api.deepseek.com
LLM_CLOUD_API_KEY=<你的密钥>
LLM_CLOUD_MODEL=deepseek-flash
LLM_TIMEOUT_SECONDS=20
```

```dotenv
# 本地 Ollama 模式：容器访问宿主机 Ollama
LLM_PROVIDER=local
LLM_OLLAMA_BASE_URL=http://host.docker.internal:11434
LLM_OLLAMA_MODEL=qwen2.5:3b-instruct
```

> 详细的上云部署（jar / systemd）与大模型切换见 `deploy/README.md`。
