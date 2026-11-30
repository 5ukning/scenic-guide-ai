# Scenic-Guide-AI（景区智能导览客服系统）

基于知识库的智能问答客服系统，为游客提供讲解问答与个性化路线推荐，并为景区管理员提供知识库维护、FAQ 管理、会话记录与运营统计能力。

项目采用 B/S 架构，前后端分离，使用免费开源大模型配合本地检索实现知识库问答，不依赖付费 API，无 GPU 环境也可运行。

---

## 1. 项目范围

| 角色 | 主要功能 |
| --- | --- |
| 游客 | 提问咨询、查看讲解内容、获取个性化路线推荐 |
| 景区管理员 | 知识库维护、FAQ 管理、查看会话记录与运营统计 |

| 模块 | 功能 |
| --- | --- |
| M1 知识库管理 | 上传 / 编辑 / 删除 txt、md、pdf 文档；自动切片建索引；FAQ 批量导入 |
| M2 智能问答与多轮对话 | 基于知识库回答并标注来源；支持连续追问；无相关内容时不编造 |
| M3 个性化路线推荐 | 按兴趣标签推荐路线与讲解重点；查看路线详情 |
| M4 会话记录与运营统计 | 会话列表与消息详情；服务人次、热门问题、满意度统计；按时间筛选 |
| M5 后台管理 | 管理员登录与权限控制；知识库文档权限管理；欢迎语与推荐路线配置 |

---

## 2. 技术栈

> 版本写到大版本即可；精确版本由 `pom.xml`、`package-lock.json` 和 Docker 镜像标签锁定，禁止写“最新版”。
> 当前项目版本：`v0.1.0-SNAPSHOT`。

| 项目 | 选型与版本 |
| --- | --- |
| 后端框架 / 运行环境 | Spring Boot 3.3 + JDK 17 + Maven 3.9 |
| 前端框架 / 运行环境 | Vue 3.5 + Vite 7 + TypeScript 5 + Node 24 LTS |
| UI 组件库 | Element Plus 2 + ECharts 5 |
| 数据库 | MySQL 8.0（使用 `ngram` 中文全文索引） |
| 检索方案 | 本地关键词检索：MySQL `FULLTEXT` + `ngram` 分词 |
| 大模型 | Ollama 0.4 + `qwen2.5:3b-instruct`，CPU 可运行，不使用付费 API |
| ORM | MyBatis-Plus 3.5 |
| 数据库迁移 | Flyway 10 |
| 鉴权 | Spring Security 6 + JWT |
| 返回格式 | `Result<T>` + `ErrorCode` 枚举 + `PageResult<T>` |
| 接口文档 | springdoc-openapi 2（Swagger UI） |
| 文档解析 | Apache Tika 2 |
| 测试 | JUnit 5 + Mockito；前端 Vitest |
| 部署 | Docker + Docker Compose + Nginx |
| 代码规范 | 前端 ESLint + Prettier；后端 Spotless；pre-commit |

---

## 3. 目录约定

```text
scenic-guide-ai/
├── backend/                         # Spring Boot 后端
│   └── src/main/java/com/scenic/guide/
│       ├── common/                  # 统一返回体 Result、分页 PageResult、错误码、异常
│       ├── config/                  # 全局配置：MybatisPlusConfig / SecurityConfig
│       ├── security/                # JWT 鉴权：JwtUtil / JwtAuthenticationFilter
│       └── modules/                 # 按业务模块纵切
│           ├── knowledge/           # M1 知识库管理（FAQ 样板链路）
│           ├── chat/                # M2 智能问答
│           ├── route/               # M3 路线推荐
│           ├── stats/               # M4 会话与统计
│           └── admin/               # M5 后台管理（登录 / 退出）
├── frontend/                        # Vue3 前端
│   └── src/
│       ├── views/<模块名>/          # 页面只放对应模块目录
│       ├── api/<模块名>.ts          # 接口只放对应模块文件
│       ├── common/                  # 公共组件（TablePage 等），由指定 owner 维护
│       ├── layout/                  # MainLayout / MainHeader / Sidebar
│       ├── router/                  # 由组长统一维护
│       └── stores/                  # Pinia 状态（app）
├── doc/                             # 需求 / 设计 / 测试材料
│   ├── 00-题目要求/                 # 题目要求与评分标准
│   ├── 01-需求/                     # 需求文档
│   ├── 02-概要设计/                 # 概要、非功能、技术栈说明
│   ├── 03-前端设计/                 # 页面编号、原型与截图
│   ├── 03-协作/                     # 开发任务文档、骨架冻结记录
│   ├── 04-后端设计/                 # 后端与功能设计
│   ├── 05-接口设计/                 # 接口约定（字段以 api.yaml 为准）
│   ├── 06-数据库设计/               # 12 张表与 ER 关系
│   ├── 07-安全与权限设计/           # 鉴权与权限设计
│   ├── 08-部署与运行设计/           # 部署与运行说明
│   ├── 09-测试/                     # 测试计划、用例与报告
│   └── 99-归档/                     # 旧版归档
├── api.yaml                         # 全组接口契约（OpenAPI 3.0），纳入 Git
├── sql/
│   ├── migration/                   # Flyway 迁移脚本（只新增不改历史）
│   └── seed/                        # 种子数据脚本
├── docker-compose.yml               # 一键启动入口
├── AGENTS.md                        # AI 编码边界规则
└── README.md
```

> 注意：接口契约固定放在仓库根目录 `api.yaml`，随仓库分发，禁止另建副本；迁移脚本只新增，命名 `V<日期><序号>__<说明>.sql`。骨架、公共能力、路由注册与目录边界的冻结基线见 `doc/03-协作/骨架冻结记录.md`。

---

## 4. 环境准备

| 工具 | 版本 | 校验命令 |
| --- | --- | --- |
| JDK | 17 | `java -version` |
| Maven | 3.9 | `mvn -v` |
| Node | 24 LTS | `node -v` |
| MySQL | 8.0 | `mysql --version` |
| Ollama | 0.4 | `ollama -v` |
| Docker | 最新稳定版 | `docker -v` |

首次运行前拉取模型：

```bash
ollama pull qwen2.5:3b-instruct
```

---

## 5. 一键启动

> 该方式依赖仓库根目录的 `docker-compose.yml`，在骨架搭建阶段补齐后使用。

```bash
docker compose up -d
docker compose logs -f backend
```

服务地址：

| 服务 | 地址 |
| --- | --- |
| 前端 | http://localhost:5173 |
| 后端 | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| 健康检查 | http://localhost:8080/actuator/health |
| MySQL | localhost:3306 |

演示账号：

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 游客 | `visitor01` | `123456` |
| 管理员 | `admin` | `123456` |

> 以上为本地演示用的示例账号，仅用于开发演示；部署到正式环境前必须更换。

---

## 6. 本地开发启动

> 免安装版 MySQL 由计划任务 `MySQL80` 托管常驻，未启动时先手动拉起：`Start-ScheduledTask -TaskName MySQL80`（或运行 `start-mysql.bat`），否则后端会因连不上库启动失败。

数据库初始化（文件名以 `sql/` 目录实际结构为准）：

```bash
mysql -u root -p < sql/migration/V20261127001__create_all_tables.sql
mysql -u root -p < sql/seed/V20261127001__seed_all.sql
```

启动后端：

```bash
cd backend
mvn spring-boot:run
```

启动前端：

```bash
cd frontend
npm ci
npm run dev
```

> 本地直连 MySQL 时需通过环境变量注入 `DB_PASSWORD`（dev 配置默认无密码），例如 `DB_PASSWORD=你的密码 mvn spring-boot:run`。

---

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

## 8. 模块开发样板链路（阶段二复制用）

> 阶段二各模块（M1 知识库 / M2 问答 / M3 路线 / M4 统计 / M5 后台）按此模板复制；以 M1 的 FAQ 子模块为最小完整示例（`modules/knowledge/` + `views/knowledge/` + `api/knowledge.ts`）。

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
