# Batch Image Rotate - Android App V40 📱

A powerful batch image rotation Android app with automatic system language detection, voucher redemption, user authentication, and sharing features.

## ✨ Features

### Core Features
- 🔄 **Batch Image Rotation** — Rotate images at any angle with quick 90°/180°/270° buttons
- 📁 **Multiple Import Methods** — Gallery selection, camera capture, folder batch import
- 🌐 **Auto-follow System Language** — Automatically adapts to Chinese/English
- 📤 **Sharing** — WeChat, QQ, and system share support
- 💾 **Export & Save** — Customizable save path with batch export

### User System
- 👤 **WeChat Login / Phone Login** — Dual authentication
- 🎫 **Voucher Redemption** — Unlock paid features with voucher codes
- 📋 **User Agreement & Privacy Policy** — Full compliance
- 🎨 **Splash Screen & Branding** — Professional UI design

### Admin Backend
- 👥 **User Management** — Review, authorize, delete users
- 🎫 **Voucher Management** — Generate, view, delete vouchers
- 📊 **Statistics** — User count, redemption records
- 📱 **Firmware Management** — Version control

### Backend Service
- 🔐 **JWT Authentication** — Secure login mechanism
- 💰 **Payment API** — Voucher verification and redemption
- 📱 **User API** — Complete RESTful API
- 🗄️ **SQLite Database** — Lightweight local storage

## 🏗️ Project Structure

```
batch-image-rotate/
├── app/                          # Android Client (Kotlin)
│   └── src/main/
│       └── java/com/rotate/batchimage/
│           ├── MainActivity.kt          # Main UI (image list + rotation)
│           ├── LoginActivity.kt         # WeChat login
│           ├── PhoneLoginActivity.kt    # Phone login
│           ├── SplashActivity.kt        # Splash screen
│           ├── RedeemActivity.kt        # Voucher redemption
│           ├── ShareActivity.kt         # Share functionality
│           ├── AboutActivity.kt         # About page
│           ├── ImageAdapter.kt          # Image list adapter
│           ├── ImageRotateUtil.kt       # Rotation utility
│           └── ...
├── backend/                      # Node.js Backend
│   ├── src/
│   │   ├── routes/              # API routes
│   │   ├── models/              # Database models
│   │   └── middleware/          # Middleware
│   └── Dockerfile
└── gradle/                       # Gradle build tools
```

## 🚀 Quick Start

### Android Build

```bash
cd batch-image-rotate

# Option 1: Android Studio
# Open project → Build → Build APK(s)

# Option 2: Command line
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Backend Deployment

```bash
cd backend
npm install
cp .env.example .env
npm start

# Or with Docker
docker-compose up -d
```

## 📋 Requirements

- **Android**: 7.0+ (API 24+)
- **Kotlin**: 1.9+
- **Gradle**: 8.2+
- **JDK**: 17+

## 🛠️ Tech Stack

| Module | Technology |
|--------|-----------|
| Client | Kotlin + ViewBinding + Glide + OkHttp |
| Backend | Node.js + Express + SQLite + JWT |
| Login | WeChat SDK + Phone Verification |
| Payment | Voucher Redemption System |
| Deploy | Docker + Nginx |

## 📝 Version History

| Version | Notes |
|---------|-------|
| V1-V10 | Basic feature iteration |
| V11-V20 | UI optimization, agreement confirmation |
| V21-V30 | Multi-language support, login fixes |
| V31-V40 | Auto language detection, voucher system, sharing |

## 📄 License

MIT
