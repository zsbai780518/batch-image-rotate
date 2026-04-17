# 批量图片旋转 - 后端服务

## 功能

- 用户认证（设备 ID / 邮箱密码）
- 订阅管理（周卡/月卡/年卡）
- 使用次数追踪（每天 3 次免费）
- 支付回调处理（微信/支付宝/Google Play/Apple）

## 本地开发

### 环境要求

- Node.js >= 18
- MongoDB

### 安装

```bash
# 安装依赖
npm install

# 复制环境配置
cp .env.example .env

# 编辑 .env 文件，填入你的配置

# 启动服务
npm run dev
```

### 环境配置 (.env)

```bash
# MongoDB 连接
MONGODB_URI=mongodb://localhost:27017/batch-rotate

# JWT 密钥（生产环境务必修改）
JWT_SECRET=your-super-secret-key

# 微信支付
WECHAT_APP_ID=wx_xxx
WECHAT_MCH_ID=xxx
WECHAT_API_KEY=xxx

# 支付宝
ALIPAY_APP_ID=xxx
ALIPAY_PRIVATE_KEY=xxx
ALIPAY_PUBLIC_KEY=xxx
```

## API 接口

### 认证
- `POST /api/auth/register` - 设备注册
- `POST /api/auth/login` - 邮箱登录
- `GET /api/auth/verify` - 验证令牌

### 使用管理
- `GET /api/usage/check` - 检查使用状态
- `POST /api/usage/record` - 记录使用
- `GET /api/usage/history` - 使用历史

### 订阅
- `GET /api/subscriptions/plans` - 套餐列表
- `GET /api/subscriptions/status` - 订阅状态
- `POST /api/subscriptions/create` - 创建订单
- `POST /api/subscriptions/activate` - 激活订阅
- `POST /api/subscriptions/cancel` - 取消订阅

### 支付回调
- `POST /api/payment/wechat/notify` - 微信支付回调
- `POST /api/payment/alipay/notify` - 支付宝回调
- `POST /api/payment/google/verify` - Google Play 验证
- `POST /api/payment/apple/verify` - Apple IAP 验证

## Docker 部署

```bash
# 构建镜像
docker build -t batch-rotate-backend .

# 运行容器
docker run -d \
  -p 3000:3000 \
  -e MONGODB_URI=mongodb://mongo:27017/batch-rotate \
  -e JWT_SECRET=your-secret \
  --name batch-rotate \
  batch-rotate-backend
```

## 生产部署

### 1. 云服务器（推荐）

使用 Docker Compose 部署：

```yaml
version: '3'
services:
  mongo:
    image: mongo:6
    volumes:
      - mongo_data:/data/db
    restart: always

  app:
    build: .
    environment:
      - MONGODB_URI=mongodb://mongo:27017/batch-rotate
      - JWT_SECRET=${JWT_SECRET}
      - WECHAT_APP_ID=${WECHAT_APP_ID}
      - WECHAT_MCH_ID=${WECHAT_MCH_ID}
      - WECHAT_API_KEY=${WECHAT_API_KEY}
      - ALIPAY_APP_ID=${ALIPAY_APP_ID}
      - ALIPAY_PRIVATE_KEY=${ALIPAY_PRIVATE_KEY}
      - ALIPAY_PUBLIC_KEY=${ALIPAY_PUBLIC_KEY}
    ports:
      - "3000:3000"
    depends_on:
      - mongo
    restart: always

volumes:
  mongo_data:
```

### 2. 域名和 HTTPS

使用 Nginx 反向代理 + Let's Encrypt 证书：

```nginx
server {
    listen 80;
    server_name api.yourdomain.com;
    
    location / {
        proxy_pass http://localhost:3000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

## 支付配置

### 微信支付

1. 注册微信开放平台账号
2. 创建应用，获取 AppID
3. 申请商户号，获取 MCH_ID
4. 配置 API 密钥
5. 设置回调 URL

### 支付宝

1. 注册支付宝开放平台
2. 创建应用，获取 AppID
3. 生成应用私钥
4. 上传公钥到支付宝
5. 设置回调 URL

### Google Play

1. 创建 Google Play 开发者账号（$25）
2. 在 Google Play Console 创建应用
3. 配置应用内商品（订阅）
4. 创建服务账号，下载 JSON 密钥

### Apple In-App Purchase

1. 注册 Apple Developer 账号（$99/年）
2. 在 App Store Connect 创建应用
3. 配置应用内购买项目（订阅）
4. 获取共享密钥

## 安全建议

1. **JWT_SECRET** 使用强随机字符串
2. 生产环境启用 **HTTPS**
3. 配置 **CORS** 白名单
4. 定期备份 **MongoDB** 数据
5. 监控异常登录和支付回调

## 监控

建议集成：
- Sentry（错误监控）
- Prometheus + Grafana（性能监控）
- 日志服务（ELK / 阿里云日志服务）
