# 云服务器部署与大模型模式切换

## 〇、Docker Compose 部署（推荐，一键起全套）

```bash
# 1. 服务器装 Docker：curl -fsSL https://get.docker.com | sh
#    并在域名控制台将域名 A 记录解析到服务器公网 IP

# 2. 准备环境文件（含 MySQL、JWT、大模型云端 key）
cp deploy/env.docker .env && vi .env    # 填数据库密码、JWT_SECRET、智谱/DeepSeek key
chmod 600 .env

# 3. 构建并启动（MySQL 初始化 + Flyway 自动建表导入数据，全自动）
docker compose up -d --build

# 4. 验证：4 个服务应全部 Up，mysql 显示 healthy
docker compose ps
docker compose logs -f backend    # 看到 "Started ...Application" 即成功
```

常用运维：改 `.env` 后用 `docker compose up -d` 重建生效（`restart` 不重新读环境变量）；
`docker compose down -v` 删除容器和数据卷（数据卷含库数据，删除不可恢复）。

## 一、jar 部署（不用 Docker 时）

```bash
# 1. 服务器装好 JDK 17、MySQL 8，建库 scenic_guide（Flyway 首次启动自动建表）
#    本地模式另装 Ollama：curl -fsSL https://ollama.com/install.sh | sh
#    ollama pull qwen2.5:3b-instruct

# 2. 本机构建 jar 并上传
mvn -q -DskipTests package
scp backend/target/scenic-guide-backend-*.jar server:/opt/scenic/backend/

# 3. 服务器上准备环境文件
cp deploy/env.cloud .env      # 或 env.local
vi .env                        # 填 DB 密码、JWT_SECRET、API key
chmod 600 .env                 # 收紧权限，防密钥泄露

# 4. 启动
./deploy/start-backend.sh
```

## 二、切换大模型模式（随时）

| 操作 | 命令 |
| --- | --- |
| 切到云端 API | `cp deploy/env.cloud .env && vi .env` → 重启 |
| 切到本地 Ollama | `cp deploy/env.local .env` → 重启 |
| 重启 | 杀掉旧进程后重跑 `./deploy/start-backend.sh`（或 `systemctl restart scenic`） |

生效机制：所有 `llm.*` 项都是启动时从环境变量注入（见 `application.yml`），重启后端即生效，无需改代码或重新打包。

## 三、验证切换成功

1. 登录后在对话页问一个 **FAQ 里没有**的问题（如「帮我规划带小孩的一日游」）——回答带多条来源引用即模型真通了。
2. 失败排查：看后端日志 `大模型调用失败（provider=xxx）` 警告行；本地模式还要确认 `ollama serve` 在跑（`curl http://localhost:11434/api/tags`）。

## 四、systemd 常驻（推荐）

```ini
# /etc/systemd/system/scenic.service
[Unit]
After=network.target mysql.service
[Service]
WorkingDirectory=/opt/scenic
EnvironmentFile=/opt/scenic/.env
# 注意：systemd 不展开通配符，ExecStart 必须写确定的 jar 文件名
ExecStart=/usr/bin/java -jar /opt/scenic/backend/scenic-guide-backend-0.1.0-SNAPSHOT.jar
Restart=on-failure
[Install]
WantedBy=multi-user.target
```

切换模式时：改 `/opt/scenic/.env` → `systemctl restart scenic`。

## 五、安全红线

- `.env` 含 API key 与 JWT 密钥：`chmod 600`，**严禁提交 git / 打进镜像 / 写进日志**。
- `JWT_SECRET` 必须 ≥ 32 字节随机串（`openssl rand -base64 48`）。
- 本地模式超时已放宽（`LLM_TIMEOUT_SECONDS=30`），云服务器无 GPU 时 3B 模型勉强可用，正式演示建议云端模式。
