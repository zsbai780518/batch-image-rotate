# 批量图片旋转 - Android App V40 📱

一款功能强大的批量图片旋转 Android 应用，支持系统语言自动跟随，内置卡密兑换、用户认证、分享等完整功能。

## ✨ 功能特性

### 核心功能
- 🔄 **批量图片旋转** — 支持任意角度旋转，90°/180°/270° 快捷按钮
- 📁 **多种导入方式** — 相册选择、相机拍照、文件夹批量导入
- 🌐 **系统语言自动跟随** — 自动检测并适配中文/英文
- 📤 **分享功能** — 支持微信、QQ、系统分享
- 💾 **导出保存** — 可选择保存路径，支持批量导出

### 用户系统
- 👤 **微信登录 / 手机号登录** — 双认证方式
- 🎫 **卡密兑换系统** — 支持付费功能解锁
- 📋 **用户协议 & 隐私政策** — 合规完整
- 🎨 **启动页 & 品牌展示** — 专业 UI 设计

### 管理后台
- 👥 **用户管理** — 审核、授权、删除用户
- 🎫 **卡密管理** — 生成、查看、删除卡密
- 📊 **数据统计** — 用户数、兑换记录
- 📱 **固件管理** — 版本管理

### 后端服务
- 🔐 **JWT 认证** — 安全登录机制
- 💰 **支付接口** — 卡密验证与兑换
- 📱 **用户 API** — 完整的 RESTful API
- 🗄️ **SQLite 数据库** — 轻量级本地存储

## 🏗️ 项目结构

```
batch-image-rotate/
├── app/                          # Android 客户端 (Kotlin)
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rotate/batchimage/
│       │   ├── MainActivity.kt          # 主界面（图片列表+旋转）
│       │   ├── LoginActivity.kt         # 微信登录
│       │   ├── PhoneLoginActivity.kt    # 手机号登录
│       │   ├── SplashActivity.kt        # 启动页
│       │   ├── RedeemActivity.kt        # 卡密兑换
│       │   ├── ShareActivity.kt         # 分享功能
│       │   ├── AboutActivity.kt         # 关于页面
│       │   ├── ImageAdapter.kt          # 图片列表适配器
│       │   ├── ImageRotateUtil.kt       # 旋转工具类
│       │   ├── ImageItem.kt             # 数据模型
│       │   ├── api/PaymentApi.kt        # 支付 API
│       │   ├── model/PaymentModels.kt   # 数据模型
│       │   └── payment/PaymentManager.kt # 支付管理
│       └── res/
│           ├── layout/                  # 界面布局 XML
│           ├── drawable/                # 图标资源
│           ├── values/                  # 中英文字符串
│           └── values-zh/               # 中文本地化
├── backend/                      # Node.js 后端服务
│   ├── src/
│   │   ├── routes/              # API 路由
│   │   ├── models/              # 数据库模型
│   │   ├── middleware/          # 中间件
│   │   └── utils/               # 工具函数
│   ├── config/                  # 配置文件
│   ├── package.json
│   └── Dockerfile
├── gradle/                       # Gradle 构建工具
└── README.md / README.en.md
```

## 🚀 快速开始

### Android 客户端构建

```bash
cd batch-image-rotate

# 方式1：使用 Android Studio
# 打开项目 → Build → Build Bundle(s) / APK(s)

# 方式2：命令行构建
./gradlew assembleDebug
# APK 输出位置: app/build/outputs/apk/debug/app-debug.apk

./gradlew assembleRelease
# APK 输出位置: app/build/outputs/apk/release/app-release.apk
```

### 后端服务部署

```bash
cd backend

# 安装依赖
npm install

# 配置环境变量
cp .env.example .env
# 编辑 .env 填入配置

# 启动服务
npm start
# 或 Docker 部署
docker-compose up -d
```

## 📋 系统要求

- **Android**: 7.0+ (API 24+)
- **Kotlin**: 1.9+
- **Gradle**: 8.2+
- **JDK**: 17+

## 🛠️ 技术栈

| 模块 | 技术 |
|------|------|
| 客户端 | Kotlin + ViewBinding + Glide + OkHttp |
| 后端 | Node.js + Express + SQLite + JWT |
| 登录 | 微信 SDK + 手机号验证 |
| 支付 | 卡密兑换系统 |
| 部署 | Docker + Nginx |

## 📝 版本历史

| 版本 | 说明 |
|------|------|
| V1-V10 | 基础功能迭代 |
| V11-V20 | UI 优化、协议确认 |
| V21-V30 | 多语言支持、登录修复 |
| V31-V40 | 语言自动跟随、卡密兑换、分享功能 |

## 📄 License

MIT
