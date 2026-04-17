#!/bin/bash

# 批量图片旋转后端 - API 测试脚本

BASE_URL="${BASE_URL:-http://localhost:3000}"
TOKEN=""

echo "======================================"
echo "  批量图片旋转后端 - API 测试"
echo "======================================"
echo "API 地址：$BASE_URL"
echo ""

# 1. 健康检查
echo "1️⃣  健康检查..."
curl -s "$BASE_URL/health" | jq .
echo ""

# 2. 设备注册
echo "2️⃣  设备注册..."
REGISTER_RESPONSE=$(curl -s -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "deviceId": "test_device_'$(date +%s)'",
    "platform": "android"
  }')

echo "$REGISTER_RESPONSE" | jq .
TOKEN=$(echo "$REGISTER_RESPONSE" | jq -r '.token')
echo "✅ Token: $TOKEN"
echo ""

# 3. 验证令牌
echo "3️⃣  验证令牌..."
curl -s "$BASE_URL/api/auth/verify" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

# 4. 查询订阅套餐
echo "4️⃣  查询订阅套餐..."
curl -s "$BASE_URL/api/subscriptions/plans" | jq .
echo ""

# 5. 检查使用状态
echo "5️⃣  检查使用状态..."
curl -s "$BASE_URL/api/usage/check" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

# 6. 创建订单（测试）
echo "6️⃣  创建订单..."
ORDER_RESPONSE=$(curl -s -X POST "$BASE_URL/api/subscriptions/create" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "planId": "monthly",
    "paymentProvider": "wechat"
  }')

echo "$ORDER_RESPONSE" | jq .
ORDER_ID=$(echo "$ORDER_RESPONSE" | jq -r '.orderId')
echo "✅ 订单 ID: $ORDER_ID"
echo ""

# 7. 激活订阅（模拟支付成功）
echo "7️⃣  激活订阅..."
curl -s -X POST "$BASE_URL/api/subscriptions/activate" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d "{
    \"orderId\": \"$ORDER_ID\",
    \"paymentProvider\": \"wechat\",
    \"providerSubscriptionId\": \"test_sub_id\"
  }" | jq .
echo ""

# 8. 查询订阅状态
echo "8️⃣  查询订阅状态..."
curl -s "$BASE_URL/api/subscriptions/status" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

# 9. 记录使用
echo "9️⃣  记录使用..."
curl -s -X POST "$BASE_URL/api/usage/record" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

# 10. 查询使用历史
echo "🔟  查询使用历史..."
curl -s "$BASE_URL/api/usage/history" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

# 11. 获取用户信息
echo "1️⃣1️⃣  获取用户信息..."
curl -s "$BASE_URL/api/users/me" \
  -H "Authorization: Bearer $TOKEN" | jq .
echo ""

echo "======================================"
echo "  ✅ 测试完成！"
echo "======================================"
