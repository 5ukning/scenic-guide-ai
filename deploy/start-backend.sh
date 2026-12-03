#!/usr/bin/env bash
# ============================================================
# 后端启动脚本（云服务器用）
# 用法：
#   ./start-backend.sh            # 读 .env 启动
#   ./start-backend.sh env.cloud  # 指定环境文件启动
# 切换大模型模式 = cp env.cloud .env（或 env.local）+ 重跑本脚本
# ============================================================
set -euo pipefail
cd "$(dirname "$0")/.."

ENV_FILE="${1:-.env}"
if [ ! -f "$ENV_FILE" ]; then
  echo "❌ 找不到环境文件: $ENV_FILE"
  echo "   先执行: cp deploy/env.local .env && vi .env"
  exit 1
fi
# set -a 让 source 进来的变量自动 export 给 java 进程
set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

JAR=$(ls backend/target/scenic-guide-backend-*.jar 2>/dev/null | head -1 || true)
if [ -z "${JAR:-}" ]; then
  echo "❌ 未找到 jar 包，请先构建：mvn -q -DskipTests package"
  exit 1
fi

echo "🚀 启动后端（llm.provider=$LLM_PROVIDER, profile=$SPRING_PROFILES_ACTIVE）"
exec java -jar "$JAR"
