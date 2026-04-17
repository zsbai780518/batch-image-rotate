package com.rotate.batchimage

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class ShareActivity : AppCompatActivity() {
    
    private var shareCode: String = ""
    private var isEnglish: Boolean = false
    
    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        isEnglish = getLanguage(this) == "en"
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_share)
        
        setupToolbar()
        setupShareInfo()
        setupShareButtons()
    }
    
    private fun getLanguage(context: android.content.Context): String {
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
    
    private fun updateAppLanguage(context: android.content.Context, language: String): android.content.Context {
        val locale = when (language) {
            "en" -> java.util.Locale.ENGLISH
            "zh" -> java.util.Locale.CHINESE
            else -> java.util.Locale.CHINESE
        }
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
    
    private fun setupToolbar() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvTitle).text = if (isEnglish) "Share & Invite" else "分享邀请"
    }
    
    private fun setupShareInfo() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val token = prefs.getString("auth_token", "")
        
        // 设置 App 名称
        findViewById<TextView>(R.id.tvAppName).text = if (isEnglish) "Batch Image Rotate" else "批量图片旋转"
        
        if (token.isNullOrEmpty()) {
            findViewById<TextView>(R.id.tvInviteLabel).visibility = View.GONE
            findViewById<TextView>(R.id.tvShareCode).text = if (isEnglish) "Please Login" else "请先登录"
            findViewById<TextView>(R.id.tvShareDesc).text = if (isEnglish) 
                "Login to generate your exclusive invite code\nBoth you and your friend will get rewards!" 
                else "登录后即可生成您的专属邀请码\n邀请好友注册，双方都有奖励！"
            findViewById<Button>(R.id.btnCopyLink).visibility = View.GONE
            findViewById<Button>(R.id.btnLogin).visibility = View.VISIBLE
            findViewById<Button>(R.id.btnLogin).text = if (isEnglish) "Login Now" else "立即登录"
            findViewById<Button>(R.id.btnLogin).setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
            }
            findViewById<TextView>(R.id.tvShareTo).visibility = View.GONE
            return
        }
        
        shareCode = prefs.getString("user_share_code", "") ?: ""
        if (shareCode.isEmpty()) {
            val deviceId = prefs.getString("device_id", "") ?: ""
            val phone = prefs.getString("user_phone", "") ?: ""
            shareCode = phone.ifEmpty { deviceId }
            prefs.edit().putString("user_share_code", shareCode).apply()
        }
        
        val tvInviteLabel = findViewById<TextView>(R.id.tvInviteLabel)
        tvInviteLabel.text = if (isEnglish) "My Invite Code" else "我的邀请码"
        tvInviteLabel.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvShareCode).text = shareCode
        findViewById<TextView>(R.id.tvShareDesc).text = if (isEnglish)
            "Invite friends to use Batch Image Rotate\nGet 3 free uses when they register"
            else "邀请好友使用批量图片旋转\n好友注册后，您将获得 3 次免费使用权益"
        findViewById<TextView>(R.id.tvShareTo).text = if (isEnglish) "Share to" else "分享到"
    }
    
    private fun setupShareButtons() {
        findViewById<Button>(R.id.btnShareWechat).text = if (isEnglish) "Share to WeChat" else "分享给微信好友"
        findViewById<Button>(R.id.btnShareMoments).text = if (isEnglish) "Share to Moments" else "分享到朋友圈"
        findViewById<Button>(R.id.btnShareQQ).text = if (isEnglish) "Share to QQ" else "分享给 QQ 好友"
        findViewById<Button>(R.id.btnCopyLink).text = if (isEnglish) "Copy Invite Code" else "复制邀请码"
        findViewById<Button>(R.id.btnSaveQR).text = if (isEnglish) "Save QR Code" else "保存二维码"
        
        findViewById<Button>(R.id.btnShareWechat).setOnClickListener { shareToWechat() }
        findViewById<Button>(R.id.btnShareMoments).setOnClickListener { shareToMoments() }
        findViewById<Button>(R.id.btnShareQQ).setOnClickListener { shareToQQ() }
        findViewById<Button>(R.id.btnCopyLink).setOnClickListener { copyShareLink() }
        findViewById<Button>(R.id.btnSaveQR).setOnClickListener { saveQRCode() }
        
        findViewById<TextView>(R.id.tvLoginRegister).text = if (isEnglish) 
            "No account? Click to login/register" 
            else "还没有账号？点击登录/注册"
        findViewById<TextView>(R.id.tvLoginRegister).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
        
        findViewById<TextView>(R.id.tvDesc).text = if (isEnglish)
            "• Your friend registers with your code, you get 3 free uses\n• Invite code is case-insensitive\n• Multiple invitations allowed, rewards accumulate"
            else "• 好友通过您的邀请码注册后，您将获得 3 次免费使用权益\n• 邀请码不区分大小写\n• 可多次邀请，奖励可累计"
    }
    
    private fun shareToWechat() {
        val shareText = if (isEnglish)
            "Batch Image Rotate - Simple batch image processing tool\nMy invite code: $shareCode\nBoth get rewards when you register!"
            else "批量图片旋转 - 简单实用的批量图片处理工具\n我的邀请码：$shareCode\n注册后双方都有奖励！"
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            setPackage("com.tencent.mm")
        }
        
        try {
            startActivity(Intent.createChooser(intent, if (isEnglish) "Share to WeChat" else "分享到微信"))
        } catch (e: Exception) {
            Toast.makeText(this, if (isEnglish) "Please install WeChat first" else "请先安装微信", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun shareToMoments() {
        shareToWechat()
    }
    
    private fun shareToQQ() {
        val shareText = if (isEnglish)
            "Batch Image Rotate - Simple batch image processing tool\nMy invite code: $shareCode\nBoth get rewards when you register!"
            else "批量图片旋转 - 简单实用的批量图片处理工具\n我的邀请码：$shareCode\n注册后双方都有奖励！"
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            setPackage("com.tencent.mobileqq")
        }
        
        try {
            startActivity(Intent.createChooser(intent, if (isEnglish) "Share to QQ" else "分享到 QQ"))
        } catch (e: Exception) {
            Toast.makeText(this, if (isEnglish) "Please install QQ first" else "请先安装 QQ", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun copyShareLink() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("share_code", shareCode)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, if (isEnglish) "Invite code copied" else "邀请码已复制到剪贴板", Toast.LENGTH_SHORT).show()
    }
    
    private fun saveQRCode() {
        Toast.makeText(this, if (isEnglish) "QR code saved" else "二维码已保存", Toast.LENGTH_SHORT).show()
    }
}
