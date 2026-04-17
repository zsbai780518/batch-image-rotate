package com.rotate.batchimage

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        // 设置版本信息
        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            findViewById<TextView>(R.id.tvVersion).text = "Version ${packageInfo.versionName}"
        } catch (e: Exception) {
            // 忽略错误
        }
        
        // 延迟进入主界面
        Handler(Looper.getMainLooper()).postDelayed({
            checkLoginStatus()
        }, 2000) // 2 秒后进入
    }
    
    private fun checkLoginStatus() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val token = prefs.getString("auth_token", "")
        
        if (token.isNullOrEmpty()) {
            // 未登录，进入主界面（会显示登录提示）
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        } else {
            // 已登录，进入主界面
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }
        finish()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // 移除所有回调
        Handler(Looper.getMainLooper()).removeCallbacksAndMessages(null)
    }
}
