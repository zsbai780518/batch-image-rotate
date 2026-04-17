package com.rotate.batchimage

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.tencent.mm.opensdk.constants.ConstantsAPI
import com.tencent.mm.opensdk.modelmsg.SendAuth
import com.tencent.mm.opensdk.openapi.IWXAPI
import com.tencent.mm.opensdk.openapi.WXAPIFactory
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

class LoginActivity : AppCompatActivity() {
    
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var wxApi: IWXAPI
    
    companion object {
        private const val WECHAT_APP_ID = "wx_xxx" // 替换为真实的微信 AppID
        private const val REQUEST_CODE_LOGIN = 1001
    }
    
    private var isEnglish: Boolean = false
    
    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        isEnglish = getLanguage(this) == "en"
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        
        // 初始化微信 SDK
        wxApi = WXAPIFactory.createWXAPI(this, WECHAT_APP_ID, true)
        wxApi.registerApp(WECHAT_APP_ID)
        
        setupBackButton()
        setupTitles()
        setupWechatLogin()
        setupPhoneLogin()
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
    
    private fun setupTitles() {
        // App 标题和描述
        findViewById<TextView>(R.id.tvAppTitle).text = if (isEnglish) "Batch Image Rotate" else "批量图片旋转"
        findViewById<TextView>(R.id.tvAppDesc).text = if (isEnglish) "Simple and practical batch image rotation tool" else "简单实用的批量图片旋转工具"
        
        // 登录按钮
        findViewById<Button>(R.id.btnWechatLogin).text = if (isEnglish) "WeChat Login" else "微信一键登录"
        findViewById<Button>(R.id.btnPhoneLogin).text = if (isEnglish) "Phone Login" else "手机号登录"
        findViewById<TextView>(R.id.tvOtherLogin).text = if (isEnglish) "Other Login Methods" else "其他登录方式"
        findViewById<TextView>(R.id.tvAgree).text = if (isEnglish) 
            "By logging in, you agree to our Terms and Privacy Policy" 
            else "登录即代表您同意用户协议和隐私政策"
    }
    
    private fun setupBackButton() {
        findViewById<ImageView>(R.id.btnBackToHome).setOnClickListener {
            // 返回主页
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(intent)
            finish()
        }
    }
    
    private fun setupWechatLogin() {
        val btnWechatLogin = findViewById<Button>(R.id.btnWechatLogin)
        btnWechatLogin.setOnClickListener {
            wechatLogin()
        }
    }
    
    private fun setupPhoneLogin() {
        val btnPhoneLogin = findViewById<Button>(R.id.btnPhoneLogin)
        btnPhoneLogin.setOnClickListener {
            val intent = Intent(this, PhoneLoginActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun wechatLogin() {
        if (!wxApi.isWXAppInstalled) {
            Toast.makeText(this, if (isEnglish) "Please install WeChat first" else "请先安装微信", Toast.LENGTH_SHORT).show()
            return
        }
        
        val req = SendAuth.Req()
        req.scope = "snsapi_userinfo"
        req.state = "batch_rotate_login"
        wxApi.sendReq(req)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == REQUEST_CODE_LOGIN) {
            // 处理微信登录回调
        }
    }
    
    fun handleWechatLoginResponse(code: String) {
        scope.launch {
            try {
                // 调用后端微信登录 API
                val client = okhttp3.OkHttpClient()
                val mediaType = "application/json; charset=utf-8".toMediaType()
                
                val json = org.json.JSONObject().apply {
                    put("code", code)
                    put("userInfo", org.json.JSONObject().apply {
                        put("nickname", "微信用户")
                    })
                }
                
                val request = okhttp3.Request.Builder()
                    .url("http://api.yourdomain.com/api/v2/auth/wechat-login")
                    .post(json.toString().toRequestBody(mediaType))
                    .build()
                
                client.newCall(request).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                        runOnUiThread {
                            Toast.makeText(this@LoginActivity, if (isEnglish) "Login failed: ${e.message}" else "登录失败：${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                        val responseBody = response.body?.string()
                        val json = try {
                            org.json.JSONObject(responseBody ?: "{}")
                        } catch (e: Exception) {
                            org.json.JSONObject()
                        }
                        
                        runOnUiThread {
                            if (response.isSuccessful && json.optBoolean("success", false)) {
                                // 保存登录状态
                                val token = json.optString("token", "")
                                getSharedPreferences("app_prefs", MODE_PRIVATE)
                                    .edit()
                                    .putString("auth_token", token)
                                    .apply()
                                
                                // 跳转到主界面
                                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                                
                                val isNewUser = json.optBoolean("isNewUser", false)
                                if (isNewUser) {
                                    Toast.makeText(this@LoginActivity, if (isEnglish) "Registration successful, welcome!" else "注册成功，欢迎！", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(this@LoginActivity, if (isEnglish) "Login successful" else "登录成功", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                val error = json.optString("error", "登录失败")
                                Toast.makeText(this@LoginActivity, if (isEnglish) "Login failed" else "登录失败", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                })
                
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, if (isEnglish) "Login failed: ${e.message}" else "登录失败：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
