#!/bin/bash

# 批量图片旋转后端服务 - 快速启动脚本

echo "======================================"
echo "  批量图片旋转 - 后端服务"
echo "======================================"

# 检查 Node.js
if ! command -v node &> /dev/null; then
    echo "❌ 错误：未找到 Node.js，请先安装 Node.js 18+"
    exit 1
fi

# 检查 npm
if ! command -v npm &> /dev/null; then
    echo "❌ 错误：未找到 npm"
    exit 1
fi

echo "✅ Node.js 版本：$(node -v)"
echo "✅ npm 版本：$(npm -v)"

# 安装依赖
echo ""
echo "📦 安装依赖..."
npm install --production

# 检查 MongoDB
echo ""
echo "🔍 检查 MongoDB..."
if command -v mongod &> /dev/null; then
    if ! pgrep -x "mongod" > /dev/null; then
        echo "⚠️  MongoDB 未运行，尝试启动..."
        sudo systemctl start mongod || echo "❌ 启动 MongoDB 失败，请手动启动"
    else
        echo "✅ MongoDB 运行中"
    fi
else
    echo "⚠️  未找到 MongoDB，请确保 MongoDB 已安装并运行"
fi

# 启动服务
echo ""
echo "🚀 启动服务..."
echo "======================================"

if [ "$1" = "dev" ]; then
    echo "运行模式：开发模式 (nodemon)"
    npx nodemon src/server.js
else
    echo "运行模式：生产模式"
    node src/server.js
fi
