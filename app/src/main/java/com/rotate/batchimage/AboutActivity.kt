package com.rotate.batchimage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class AboutActivity : AppCompatActivity() {
    
    override fun attachBaseContext(newBase: Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        
        setupToolbar()
        setupVersionInfo()
        setupClickListeners()
    }
    
    private fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences("app_prefs", MODE_PRIVATE)
        val userSetting = prefs.getString("language", null)
        
        // 检测系统语言
        val systemLocale = context.resources.configuration.locales.get(0)
        val systemLanguage = systemLocale.language.lowercase()
        val autoLanguage = if (systemLanguage == "zh" || systemLanguage.startsWith("zh")) "zh" else "en"
        
        // 如果用户没有手动设置语言，使用系统语言
        val language = userSetting ?: autoLanguage
        
        // 调试日志
        android.util.Log.d("Language", "System=$systemLanguage, User setting=${userSetting ?: "null"}, Using=$language")
        
        return language
    }
    
    private fun updateAppLanguage(context: Context, language: String): Context {
        val locale = when (language) {
            "en" -> Locale.ENGLISH
            "zh" -> Locale.CHINESE
            else -> Locale.CHINESE
        }
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
    
    private fun setupToolbar() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        
        // 设置标题
        val isEnglish = getLanguage(this) == "en"
        findViewById<TextView>(R.id.tvTitle).text = if (isEnglish) "About" else "关于"
    }
    
    private fun setupVersionInfo() {
        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            val isEnglish = getLanguage(this) == "en"
            
            findViewById<TextView>(R.id.tvAppTitle).text = if (isEnglish) "Batch Image Rotate" else "批量图片旋转"
            findViewById<TextView>(R.id.tvVersion).text = if (isEnglish) "Version: ${packageInfo.versionName} (${packageInfo.longVersionCode})" else "版本：${packageInfo.versionName} (${packageInfo.longVersionCode})"
            findViewById<TextView>(R.id.tvAppDesc).text = if (isEnglish) "A simple and practical batch image rotation tool" else "一款简单实用的批量图片旋转工具"
            
            // 功能特点列表
            setupFeaturesList(isEnglish)
        } catch (e: Exception) { }
    }
    
    private fun setupFeaturesList(isEnglish: Boolean) {
        if (isEnglish) {
            findViewById<TextView>(R.id.tvFeature1).text = "• Batch select images, process multiple at once"
            findViewById<TextView>(R.id.tvFeature2).text = "• Support left 90°, right 90°, 180° rotation"
            findViewById<TextView>(R.id.tvFeature3).text = "• Don't modify original, save as new file"
            findViewById<TextView>(R.id.tvFeature4).text = "• Auto correct EXIF orientation"
            findViewById<TextView>(R.id.tvFeature5).text = "• High quality JPEG output (95% quality)"
        }
    }
    
    private fun setupClickListeners() {
        val isEnglish = getLanguage(this) == "en"
        
        // 设置菜单项文本
        findViewById<TextView>(R.id.tvLanguageSetting).text = if (isEnglish) "Language" else "语言设置"
        findViewById<TextView>(R.id.tvProductIntro).text = if (isEnglish) "Product Introduction" else "产品介绍"
        findViewById<TextView>(R.id.tvAboutUs).text = if (isEnglish) "About Us" else "关于我们"
        findViewById<TextView>(R.id.tvContact).text = if (isEnglish) "Contact Us" else "联系客服"
        findViewById<TextView>(R.id.tvUserAgreement).text = if (isEnglish) "User Agreement" else "用户协议"
        findViewById<TextView>(R.id.tvPrivacy).text = if (isEnglish) "Privacy Policy" else "隐私政策"
        findViewById<TextView>(R.id.tvFeaturesTitle).text = if (isEnglish) "Features" else "功能特点"
        findViewById<TextView>(R.id.tvMoreTitle).text = if (isEnglish) "More" else "更多"
        
        // 分享邀请
        findViewById<TextView>(R.id.tvShare).text = if (isEnglish) "Share & Invite" else "分享邀请"
        findViewById<LinearLayout>(R.id.btnShare).setOnClickListener {
            val intent = Intent(this, ShareActivity::class.java)
            startActivity(intent)
        }
        
        // 卡密兑换
        findViewById<TextView>(R.id.tvRedeem).text = if (isEnglish) "Redeem Card" else "卡密兑换"
        findViewById<LinearLayout>(R.id.btnRedeem).setOnClickListener {
            val intent = Intent(this, RedeemActivity::class.java)
            startActivity(intent)
        }
        findViewById<TextView>(R.id.tvCopyright).text = if (isEnglish) "© 2026 Batch Image Rotate\nAll Rights Reserved" else "© 2026 批量图片旋转\nAll Rights Reserved"
        
        val btnLanguage = findViewById<LinearLayout>(R.id.btnLanguage)
        val tvCurrentLanguage = findViewById<TextView>(R.id.tvCurrentLanguage)
        
        // 显示当前语言状态
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val currentLang = prefs.getString("language", null)
        
        if (currentLang == null) {
            // 自动模式
            val systemLocale = resources.configuration.locales.get(0)
            val systemLanguage = systemLocale.language.lowercase()
            val autoLang = if (systemLanguage == "zh" || systemLanguage.startsWith("zh")) "zh" else "en"
            tvCurrentLanguage.text = if (isEnglish) "Auto ($autoLang)" else "自动 (${if (autoLang == "zh") "中文" else "English"})"
        } else {
            tvCurrentLanguage.text = if (currentLang == "zh") "中文" else "English"
        }
        
        btnLanguage.setOnClickListener { showLanguageDialog(tvCurrentLanguage) }
        findViewById<LinearLayout>(R.id.btnProductIntro).setOnClickListener { showProductIntroduction() }
        findViewById<LinearLayout>(R.id.btnAboutUs).setOnClickListener { showAboutUs() }
        findViewById<LinearLayout>(R.id.btnContact).setOnClickListener { contactCustomerService() }
        findViewById<LinearLayout>(R.id.btnUserAgreement).setOnClickListener { showUserAgreement() }
        findViewById<LinearLayout>(R.id.btnPrivacy).setOnClickListener { showPrivacyPolicy() }
    }
    
    private fun setLanguage(language: String) {
        getSharedPreferences("app_prefs", MODE_PRIVATE).edit().putString("language", language).apply()
    }
    
    private fun showLanguageDialog(tvCurrentLanguage: TextView) {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val currentLang = prefs.getString("language", null)
        val isAuto = currentLang == null
        
        // 检测系统语言
        val systemLocale = resources.configuration.locales.get(0)
        val systemLanguage = systemLocale.language.lowercase()
        val autoLang = if (systemLanguage == "zh" || systemLanguage.startsWith("zh")) "zh" else "en"
        val autoText = if (autoLang == "zh") "中文" else "English"
        
        val languages = if (isAuto) 
            arrayOf("跟随系统 ($autoText) ✓", "中文", "English") 
            else 
            arrayOf("跟随系统 ($autoText)", "中文 ✓", "English")
        val languageCodes = arrayOf("auto", "zh", "en")
        
        val currentIndex = if (isAuto) 0 else languageCodes.indexOf(currentLang) + 1
        
        val isEnglish = getLanguage(this) == "en"
        val title = if (isAuto) {
            if (isEnglish) "Current: Auto (Follow System)" else "当前：跟随系统"
        } else {
            if (isEnglish) "Select Language" else "选择语言"
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(languages, currentIndex) { dialog, which ->
                if (which == 0) {
                    // 选择跟随系统
                    prefs.edit().remove("language").apply()
                    tvCurrentLanguage.text = if (isEnglish) "Auto ($autoText)" else "自动 ($autoText)"
                } else {
                    // 选择特定语言
                    setLanguage(languageCodes[which])
                    tvCurrentLanguage.text = languages[which].replace(" ✓", "")
                }
                dialog.dismiss()
                restartApp()
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "取消", null)
            .show()
    }
    
    private fun restartApp() {
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }
    
    private fun showProductIntroduction() {
        val isEnglish = getLanguage(this) == "en"
        val title = if (isEnglish) "Product Introduction" else "产品介绍"
        val content = if (isEnglish) getEnglishProductIntro() else getChineseProductIntro()
        showAlertDialog(title, content)
    }
    
    private fun showAboutUs() {
        val isEnglish = getLanguage(this) == "en"
        val title = if (isEnglish) "About Us" else "关于我们"
        val content = if (isEnglish) getEnglishAboutUs() else getChineseAboutUs()
        showAlertDialog(title, content)
    }
    
    private fun contactCustomerService() {
        val isEnglish = getLanguage(this) == "en"
        val options = if (isEnglish) arrayOf("WeChat Customer Service", "QQ Customer Service", "Send Email") else arrayOf("微信客服", "QQ 客服", "发送邮件")
        val title = if (isEnglish) "Contact Us" else "Select Contact Method"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openWeChat(isEnglish)
                    1 -> openQQ(isEnglish)
                    2 -> openEmail(isEnglish)
                }
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "取消", null)
            .show()
    }
    
    private fun openWeChat(isEnglish: Boolean) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("weixin://")))
        } catch (e: Exception) {
            Toast.makeText(this, if (isEnglish) "WeChat not installed" else "未安装微信", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openQQ(isEnglish: Boolean) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("mqqwpa://im/chat?chat_type=wpa&uin=195610775")))
        } catch (e: Exception) {
            Toast.makeText(this, if (isEnglish) "QQ not installed" else "未安装 QQ", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openEmail(isEnglish: Boolean) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:support@batchrotate.com")
            putExtra(Intent.EXTRA_SUBJECT, if (isEnglish) "Batch Image Rotate - Feedback" else "批量图片旋转 - 问题反馈")
        }
        startActivity(Intent.createChooser(intent, if (isEnglish) "Select Email Client" else "选择邮件客户端"))
    }
    
    private fun showUserAgreement() {
        val isEnglish = getLanguage(this) == "en"
        val title = if (isEnglish) "User Agreement" else "用户协议"
        val content = if (isEnglish) getEnglishUserAgreement() else getChineseUserAgreement()
        showAlertDialog(title, content)
    }
    
    private fun showPrivacyPolicy() {
        val isEnglish = getLanguage(this) == "en"
        val title = if (isEnglish) "Privacy Policy" else "隐私政策"
        val content = if (isEnglish) getEnglishPrivacyPolicy() else getChinesePrivacyPolicy()
        showAlertDialog(title, content)
    }
    
    private fun showAlertDialog(title: String, content: String) {
        val isEnglish = getLanguage(this) == "en"
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(content)
            .setPositiveButton(if (isEnglish) "Got it" else "我知道了", null)
            .setNeutralButton(if (isEnglish) "Copy" else "复制内容") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText(title, content)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, if (isEnglish) "Copied to clipboard" else "已复制到剪贴板", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
    
    // ============ 中文内容 ============
    private fun getChineseProductIntro() = """
        |批量图片旋转 - 产品介绍
        |
        |【应用简介】
        |批量图片旋转是一款简单实用的图片处理工具，专为需要快速批量旋转图片的用户设计。
        |
        |【核心功能】
        |1. 批量处理：一次可选择多张图片，批量旋转，提高效率
        |2. 多种角度：支持左转 90°、右转 90°、旋转 180°
        |3. 保护原图：旋转后保存为新文件，不修改原始图片
        |4. 智能校正：自动处理 EXIF 方向信息，确保正确显示
        |5. 高质量输出：JPEG 95% 质量保存，平衡文件大小和画质
        |
        |【使用场景】
        |• 摄影后期：批量校正照片方向
        |• 电商运营：批量处理商品图片
        |• 文档扫描：批量调整扫描件方向
        |• 日常使用：快速旋转手机拍摄的照片
        |
        |【技术特点】
        |• 原生 Android 开发，性能流畅
        |• Material Design 设计，界面美观
        |• 本地处理，无需联网，保护隐私
        |• 占用空间小，启动快速
        |
        |【版本信息】
        |• 当前版本：1.0.0
        |• 最低系统：Android 7.0 (API 24)
        |• 目标系统：Android 14 (API 34)
        """.trimMargin()
    
    private fun getChineseAboutUs() = """
        |关于我们
        |
        |【开发团队】
        |批量图片旋转由独立开发团队精心打造，致力于为用户提供简单、高效、安全的图片处理工具。
        |
        |【我们的理念】
        |• 简单：界面简洁，操作简单，一看就会
        |• 高效：批量处理，节省时间，提高效率
        |• 安全：本地处理，不上传数据，保护隐私
        |• 免费：基础功能完全免费，付费功能自愿选择
        |
        |【联系方式】
        |• 邮箱：why131419@gmail.com
        |• 微信：zmwlkefu
        |• QQ：195610775
        |
        |【关注我们】
        |感谢您使用批量图片旋转！如果您有任何建议或问题，欢迎随时联系我们。
        |
        |我们会持续改进产品，为您提供更好的使用体验。
        """.trimMargin()
    
    private fun getChineseUserAgreement() = """
        |用户协议
        |
        |最后更新日期：2026 年 4 月 7 日
        |
        |【重要提示】
        |在使用本应用前，请您仔细阅读并理解本用户协议的全部内容。一旦您使用本应用，即表示您已同意本协议的所有条款。
        |
        |【服务内容】
        |1. 本应用提供批量图片旋转功能
        |2. 支持多种旋转角度选择
        |3. 自动保存旋转后的图片
        |
        |【用户权利】
        |1. 免费使用基础功能（每日 3 次）
        |2. 自愿选择付费订阅服务
        |3. 随时取消订阅
        |
        |【用户义务】
        |1. 不得利用本应用从事违法活动
        |2. 不得对本应用进行反向工程
        |3. 不得侵犯他人知识产权
        |
        |【免责声明】
        |1. 因不可抗力导致的服务中断，不承担责任
        |2. 用户操作失误导致的数据丢失，不承担责任
        |3. 因网络问题导致的服务异常，不承担责任
        |
        |【协议变更】
        |我们保留随时修改本协议的权利。修改后的协议一旦公布即生效。
        |
        |【联系我们】
        |如有任何疑问，请联系：why131419@gmail.com
        """.trimMargin()
    
    private fun getChinesePrivacyPolicy() = """
        |隐私政策
        |
        |最后更新日期：2026 年 4 月 7 日
        |
        |【引言】
        |我们非常重视您的隐私保护。本隐私政策说明我们如何收集、使用和保护您的个人信息。
        |
        |【信息收集】
        |本应用收集的信息包括：
        |1. 设备信息：用于识别用户和统计
        |2. 使用记录：用于实现每日免费次数限制
        |3. 订阅信息：用于管理付费服务
        |
        |【信息使用】
        |我们使用收集的信息用于：
        |1. 提供和改进服务
        |2. 管理用户订阅
        |3. 统计分析，优化产品
        |
        |【信息保护】
        |我们采取以下措施保护您的信息：
        |1. 本地存储：使用记录保存在本地
        |2. 加密传输：网络传输采用加密技术
        |3. 权限控制：严格限制内部访问权限
        |
        |【信息共享】
        |我们不会向第三方共享您的个人信息，除非：
        |1. 获得您的明确同意
        |2. 法律法规要求
        |3. 保护合法权益所必需
        |
        |【您的权利】
        |您有权：
        |1. 访问您的个人信息
        |2. 更正不准确的个人信息
        |3. 删除个人信息（注销账号）
        |
        |【政策更新】
        |我们保留随时更新本隐私政策的权利。更新后的政策将在应用内公布。
        |
        |【联系我们】
        |如有任何隐私相关问题，请联系：why131419@gmail.com
        """.trimMargin()
    
    // ============ 英文内容 ============
    private fun getEnglishProductIntro() = """
        |Batch Image Rotate - Product Introduction
        |
        |【App Introduction】
        |Batch Image Rotate is a simple and practical image processing tool designed for users who need to quickly rotate multiple images.
        |
        |【Core Features】
        |1. Batch Processing: Select multiple images at once for efficient rotation
        |2. Multiple Angles: Support left 90°, right 90°, 180° rotation
        |3. Protect Original: Save rotated images as new files without modifying originals
        |4. Smart Correction: Automatically handle EXIF orientation information
        |5. High Quality Output: JPEG 95% quality, balancing file size and image quality
        |
        |【Use Cases】
        |• Photography: Batch correct photo orientation
        |• E-commerce: Batch process product images
        |• Document Scanning: Batch adjust scanned document orientation
        |• Daily Use: Quickly rotate phone photos
        |
        |【Technical Features】
        |• Native Android development, smooth performance
        |• Material Design, beautiful interface
        |• Local processing, no internet required, privacy protection
        |• Small footprint, fast startup
        |
        |【Version Info】
        |• Current Version: 1.0.0
        |• Minimum System: Android 7.0 (API 24)
        |• Target System: Android 14 (API 34)
        """.trimMargin()
    
    private fun getEnglishAboutUs() = """
        |About Us
        |
        |【Development Team】
        |Batch Image Rotate is carefully crafted by an independent development team dedicated to providing users with simple, efficient, and secure image processing tools.
        |
        |【Our Philosophy】
        |• Simple: Clean interface, easy operation, learn at a glance
        |• Efficient: Batch processing, save time, improve efficiency
        |• Secure: Local processing, no data upload, privacy protection
        |• Free: Basic features completely free, paid features optional
        |
        |【Contact】
        |• Email: why131419@gmail.com
        |• WeChat: zmwlkefu
        |• QQ: 195610775
        |
        |【Follow Us】
        |Thank you for using Batch Image Rotate! If you have any suggestions or questions, please feel free to contact us.
        |
        |We will continue to improve the product and provide you with a better experience.
        """.trimMargin()
    
    private fun getEnglishUserAgreement() = """
        |User Agreement
        |
        |Last Updated: April 7, 2026
        |
        |【Important Notice】
        |Before using this app, please read and understand all contents of this user agreement. By using this app, you agree to all terms of this agreement.
        |
        |【Services】
        |1. This app provides batch image rotation functionality
        |2. Supports multiple rotation angle options
        |3. Automatically saves rotated images
        |
        |【User Rights】
        |1. Free use of basic features (3 times per day)
        |2. Voluntary subscription to paid services
        |3. Cancel subscription at any time
        |
        |【User Obligations】
        |1. Do not use this app for illegal activities
        |2. Do not reverse engineer this app
        |3. Do not infringe others' intellectual property rights
        |
        |【Disclaimer】
        |1. Not responsible for service interruptions due to force majeure
        |2. Not responsible for data loss due to user operation errors
        |3. Not responsible for service anomalies due to network issues
        |
        |【Agreement Changes】
        |We reserve the right to modify this agreement at any time. Modified agreements take effect upon publication.
        |
        |【Contact Us】
        |For any questions, please contact: why131419@gmail.com
        """.trimMargin()
    
    private fun getEnglishPrivacyPolicy() = """
        |Privacy Policy
        |
        |Last Updated: April 7, 2026
        |
        |【Introduction】
        |We value your privacy protection. This privacy policy explains how we collect, use, and protect your personal information.
        |
        |【Information Collection】
        |Information collected by this app includes:
        |1. Device Information: Used for user identification and statistics
        |2. Usage Records: Used to implement daily free usage limits
        |3. Subscription Information: Used to manage paid services
        |
        |【Information Use】
        |We use collected information for:
        |1. Providing and improving services
        |2. Managing user subscriptions
        |3. Statistical analysis to optimize products
        |
        |【Information Protection】
        |We take the following measures to protect your information:
        |1. Local Storage: Usage records saved locally
        |2. Encrypted Transmission: Encryption technology for network transmission
        |3. Access Control: Strictly limit internal access permissions
        |
        |【Information Sharing】
        |We will not share your personal information with third parties, except:
        |1. With your explicit consent
        |2. Required by laws and regulations
        |3. Necessary to protect legitimate rights and interests
        |
        |【Your Rights】
        |You have the right to:
        |1. Access your personal information
        |2. Correct inaccurate personal information
        |3. Delete personal information (cancel account)
        |
        |【Policy Updates】
        |We reserve the right to update this privacy policy at any time. Updated policies will be published in the app.
        |
        |【Contact Us】
        |For any privacy-related questions, please contact: why131419@gmail.com
        """.trimMargin()
}
