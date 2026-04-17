package com.rotate.batchimage

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class PhoneLoginActivity : AppCompatActivity() {
    
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var countDownTimer: CountDownTimer? = null
    private var referralCode: String = ""
    
    private var isEnglish: Boolean = false
    
    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        isEnglish = getLanguage(this) == "en"
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_phone_login)
        
        setupToolbar()
        setupTitles()
        setupSendCodeButton()
        setupLoginButton()
        setupReferralClick()
        
        // 获取推荐码（如果有）
        referralCode = intent.getStringExtra("referral_code") ?: ""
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
        findViewById<TextView>(R.id.tvTitle).text = if (isEnglish) "Phone Login" else "手机号登录"
    }
    
    private fun setupTitles() {
        // 标签
        findViewById<TextView>(R.id.tvPhoneLabel).text = if (isEnglish) "Phone Number" else "手机号"
        findViewById<TextView>(R.id.tvVerifyCodeLabel).text = if (isEnglish) "Verification Code" else "验证码"
        findViewById<TextView>(R.id.tvPasswordLabel).text = if (isEnglish) "Password (Optional)" else "密码（可选）"
        
        // TextInputLayout 的 hint
        findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPhone).hint = if (isEnglish) "Please enter phone number" else "请输入手机号"
        findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilVerifyCode).hint = if (isEnglish) "Please enter code" else "请输入验证码"
        findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPassword).hint = if (isEnglish) "Please enter password" else "请输入密码"
        
        // 按钮
        findViewById<Button>(R.id.btnSendCode).text = if (isEnglish) "Get Code" else "获取验证码"
        findViewById<Button>(R.id.btnLogin).text = if (isEnglish) "Login / Register" else "登录/注册"
        findViewById<TextView>(R.id.tvReferral).text = if (isEnglish) "Have referral code? Click to enter" else "已有推荐人？点击输入推荐码"
    }
    
    private fun setupSendCodeButton() {
        val btnSendCode = findViewById<Button>(R.id.btnSendCode)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        
        btnSendCode.setOnClickListener {
            val phone = etPhone.text.toString().trim()
            
            if (phone.isEmpty()) {
                Toast.makeText(this@PhoneLoginActivity, "请输入手机号", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) {
                Toast.makeText(this@PhoneLoginActivity, "请输入正确的手机号", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            sendSmsCode(phone, btnSendCode)
        }
    }
    
    private fun sendSmsCode(phone: String, btnSendCode: Button) {
        scope.launch {
            try {
                val client = OkHttpClient()
                val mediaType = "application/json; charset=utf-8".toMediaType()
                
                val json = JSONObject().apply {
                    put("phone", phone)
                }
                
                val request = Request.Builder()
                    .url("http://api.yourdomain.com/api/v2/auth/send-sms")
                    .post(json.toString().toRequestBody(mediaType))
                    .build()
                
                btnSendCode.isEnabled = false
                startCountDown(btnSendCode)
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            Toast.makeText(this@PhoneLoginActivity, "发送失败：${e.message}", Toast.LENGTH_SHORT).show()
                            btnSendCode.isEnabled = true
                            countDownTimer?.cancel()
                        }
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        val json = try {
                            JSONObject(responseBody ?: "{}")
                        } catch (e: Exception) {
                            JSONObject()
                        }
                        
                        runOnUiThread {
                            if (response.isSuccessful && json.optBoolean("success", false)) {
                                Toast.makeText(this@PhoneLoginActivity, "验证码已发送", Toast.LENGTH_SHORT).show()
                                // 测试环境显示验证码
                                if (BuildConfig.DEBUG) {
                                    Toast.makeText(this@PhoneLoginActivity, "测试验证码：123456", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                val error = json.optString("error", "发送失败")
                                Toast.makeText(this@PhoneLoginActivity, error, Toast.LENGTH_SHORT).show()
                                btnSendCode.isEnabled = true
                                countDownTimer?.cancel()
                            }
                        }
                    }
                })
                
            } catch (e: Exception) {
                Toast.makeText(this@PhoneLoginActivity, "发送失败：${e.message}", Toast.LENGTH_SHORT).show()
                btnSendCode.isEnabled = true
            }
        }
    }
    
    private fun startCountDown(btnSendCode: Button) {
        countDownTimer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                btnSendCode.text = "${millisUntilFinished / 1000}s 后重发"
                btnSendCode.isEnabled = false
            }
            
            override fun onFinish() {
                btnSendCode.text = "获取验证码"
                btnSendCode.isEnabled = true
            }
        }.start()
    }
    
    private fun setupLoginButton() {
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        
        btnLogin.setOnClickListener {
            val phone = findViewById<EditText>(R.id.etPhone).text.toString().trim()
            val verifyCode = findViewById<EditText>(R.id.etVerifyCode).text.toString().trim()
            val password = findViewById<EditText>(R.id.etPassword).text.toString().trim()
            
            if (phone.isEmpty()) {
                Toast.makeText(this@PhoneLoginActivity, "请输入手机号", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (verifyCode.isEmpty()) {
                Toast.makeText(this@PhoneLoginActivity, "请输入验证码", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            phoneLogin(phone, verifyCode, password)
        }
    }
    
    private fun phoneLogin(phone: String, verifyCode: String, password: String) {
        scope.launch {
            try {
                val client = OkHttpClient()
                val mediaType = "application/json; charset=utf-8".toMediaType()
                
                val json = JSONObject().apply {
                    put("phone", phone)
                    put("verifyCode", verifyCode)
                    if (password.isNotEmpty()) {
                        put("password", password)
                    }
                }
                
                val request = Request.Builder()
                    .url("http://api.yourdomain.com/api/v2/auth/phone-login")
                    .post(json.toString().toRequestBody(mediaType))
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            Toast.makeText(this@PhoneLoginActivity, "登录失败：${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        val json = try {
                            JSONObject(responseBody ?: "{}")
                        } catch (e: Exception) {
                            JSONObject()
                        }
                        
                        runOnUiThread {
                            if (response.isSuccessful && json.optBoolean("success", false)) {
                                // 保存登录状态
                                val token = json.optString("token", "")
                                getSharedPreferences("app_prefs", MODE_PRIVATE)
                                    .edit()
                                    .putString("auth_token", token)
                                    .apply()
                                
                                // 如果有推荐码，绑定推荐人
                                val userId = json.getJSONObject("user").optString("id", "")
                                if (referralCode.isNotEmpty() && userId.isNotEmpty()) {
                                    bindReferral(userId, referralCode)
                                }
                                
                                // 跳转到主界面
                                val intent = Intent(this@PhoneLoginActivity, MainActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                                
                                val isNewUser = json.optBoolean("isNewUser", false)
                                if (isNewUser) {
                                    Toast.makeText(this@PhoneLoginActivity, "注册成功，欢迎！", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(this@PhoneLoginActivity, "登录成功", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                val error = json.optString("error", "登录失败")
                                Toast.makeText(this@PhoneLoginActivity, error, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                })
                
            } catch (e: Exception) {
                Toast.makeText(this@PhoneLoginActivity, "登录失败：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun bindReferral(userId: String, referrerCode: String) {
        scope.launch {
            try {
                val client = OkHttpClient()
                val mediaType = "application/json; charset=utf-8".toMediaType()
                
                val json = JSONObject().apply {
                    put("userId", userId)
                    put("referrerCode", referrerCode)
                }
                
                val request = Request.Builder()
                    .url("http://api.yourdomain.com/api/v2/auth/referral")
                    .post(json.toString().toRequestBody(mediaType))
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        // 绑定失败不影响登录
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        val json = try {
                            JSONObject(responseBody ?: "{}")
                        } catch (e: Exception) {
                            JSONObject()
                        }
                        
                        runOnUiThread {
                            if (json.optBoolean("success", false)) {
                                val bonus = json.optInt("bonus", 0)
                                Toast.makeText(this@PhoneLoginActivity, "推荐绑定成功，推荐人获得$bonus 次奖励", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                })
                
            } catch (e: Exception) {
                // 忽略错误
            }
        }
    }
    
    private fun setupReferralClick() {
        val tvReferral = findViewById<TextView>(R.id.tvReferral)
        tvReferral.setOnClickListener {
            // 显示输入推荐码对话框
            showReferralInputDialog()
        }
    }
    
    private fun showReferralInputDialog() {
        val editText = EditText(this)
        editText.hint = "请输入推荐人手机号或 ID"
        editText.textSize = 16f
        
        android.app.AlertDialog.Builder(this)
            .setTitle("输入推荐码")
            .setView(editText)
            .setPositiveButton("确定") { _, _ ->
                referralCode = editText.text.toString().trim()
                if (referralCode.isNotEmpty()) {
                    Toast.makeText(this@PhoneLoginActivity, "推荐码已设置", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        countDownTimer?.cancel()
    }
}
