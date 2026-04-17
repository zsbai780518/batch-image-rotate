package com.rotate.batchimage

import android.os.Bundle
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

class RedeemActivity : AppCompatActivity() {
    
    private var selectedType: String = "weekly"
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var isEnglish: Boolean = false
    
    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        isEnglish = getLanguage(this) == "en"
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_redeem)
        
        setupToolbar()
        setupInstructions()
        setupTypeButtons()
        setupRedeemButton()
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
        findViewById<TextView>(R.id.tvTitle).text = if (isEnglish) "Redeem Card" else "兑换卡密"
    }
    
    private fun setupInstructions() {
        val tvTitle = findViewById<TextView>(R.id.tvInstructionTitle)
        val tvContent = findViewById<TextView>(R.id.tvInstructionContent)
        
        if (isEnglish) {
            tvTitle.text = "Instructions"
            tvContent.text = "• Card keys are case-insensitive\n• Format: XXXX-XXXX-XXXX-XXXX\n• Activates immediately after redemption\n• Can only be used once"
        } else {
            tvTitle.text = "兑换说明"
            tvContent.text = "• 卡密不区分大小写\n• 卡密格式：XXXX-XXXX-XXXX-XXXX\n• 兑换成功后立即生效\n• 卡密只能使用一次"
        }
    }
    
    private fun setupTypeButtons() {
        findViewById<TextView>(R.id.tvSelectType).text = if (isEnglish) "Select Card Type" else "选择卡密类型"
        
        val btnWeekly = findViewById<Button>(R.id.btnWeekly)
        val btnMonthly = findViewById<Button>(R.id.btnMonthly)
        val btnYearly = findViewById<Button>(R.id.btnYearly)
        
        btnWeekly.text = if (isEnglish) "Weekly" else "周卡"
        btnMonthly.text = if (isEnglish) "Monthly" else "月卡"
        btnYearly.text = if (isEnglish) "Yearly" else "年卡"
        
        updateTypeButton(btnWeekly, true)
        updateTypeButton(btnMonthly, false)
        updateTypeButton(btnYearly, false)
        
        btnWeekly.setOnClickListener {
            selectedType = "weekly"
            updateTypeButton(btnWeekly, true)
            updateTypeButton(btnMonthly, false)
            updateTypeButton(btnYearly, false)
        }
        
        btnMonthly.setOnClickListener {
            selectedType = "monthly"
            updateTypeButton(btnWeekly, false)
            updateTypeButton(btnMonthly, true)
            updateTypeButton(btnYearly, false)
        }
        
        btnYearly.setOnClickListener {
            selectedType = "yearly"
            updateTypeButton(btnWeekly, false)
            updateTypeButton(btnMonthly, false)
            updateTypeButton(btnYearly, true)
        }
    }
    
    private fun updateTypeButton(button: Button, isSelected: Boolean) {
        val color = if (isSelected) getColor(R.color.primary) else getColor(R.color.text_secondary)
        button.backgroundTintList = android.content.res.ColorStateList.valueOf(color)
        button.setTextColor(getColor(R.color.white))
    }
    
    private fun setupRedeemButton() {
        findViewById<TextView>(R.id.tvEnterCode).text = if (isEnglish) "Enter Card Key" else "输入卡密"
        
        // 设置 TextInputLayout 的 hint
        val tilCardKey = findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilCardKey)
        tilCardKey.hint = if (isEnglish) "Please enter card key" else "请输入卡密"
        
        val btnRedeem = findViewById<Button>(R.id.btnRedeem)
        btnRedeem.text = if (isEnglish) "Redeem Now" else "立即兑换"
        
        btnRedeem.setOnClickListener {
            val cardKey = findViewById<EditText>(R.id.etCardKey).text.toString().trim()
            
            if (cardKey.isEmpty()) {
                Toast.makeText(this, if (isEnglish) "Please enter card key" else "请输入卡密", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            redeemCardKey(cardKey)
        }
        
        findViewById<TextView>(R.id.tvHistory).text = if (isEnglish) "Redemption History" else "兑换记录"
    }
    
    private fun redeemCardKey(cardKey: String) {
        val btnRedeem = findViewById<Button>(R.id.btnRedeem)
        
        scope.launch {
            btnRedeem.isEnabled = false
            btnRedeem.text = if (isEnglish) "Redeeming..." else "兑换中..."
            
            try {
                val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
                val token = prefs.getString("auth_token", null)
                
                if (token == null) {
                    showError(if (isEnglish) "Please login first" else "请先登录")
                    return@launch
                }
                
                val client = OkHttpClient()
                val mediaType = "application/json; charset=utf-8".toMediaType()
                
                val json = JSONObject().apply {
                    put("code", cardKey)
                }
                
                val request = Request.Builder()
                    .url("http://api.yourdomain.com/api/cardkeys/redeem")
                    .post(json.toString().toRequestBody(mediaType))
                    .addHeader("Authorization", "Bearer $token")
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            showError(if (isEnglish) "Network error: ${e.message}" else "网络错误：${e.message}")
                            btnRedeem.isEnabled = true
                            btnRedeem.text = if (isEnglish) "Redeem Now" else "立即兑换"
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
                                val subscription = json.getJSONObject("subscription")
                                val daysRemaining = subscription.optInt("daysRemaining", 0)
                                
                                val message = if (isEnglish) {
                                    "Redeem successful!\n$daysRemaining days added."
                                } else {
                                    "兑换成功！\n已增加${daysRemaining}天。"
                                }
                                
                                Toast.makeText(this@RedeemActivity, message, Toast.LENGTH_LONG).show()
                                finish()
                            } else {
                                val error = json.optString("error", if (isEnglish) "Redeem failed" else "兑换失败")
                                showError(error)
                                btnRedeem.isEnabled = true
                                btnRedeem.text = if (isEnglish) "Redeem Now" else "立即兑换"
                            }
                        }
                    }
                })
                
            } catch (e: Exception) {
                showError(if (isEnglish) "Error: ${e.message}" else "错误：${e.message}")
                btnRedeem.isEnabled = true
                btnRedeem.text = if (isEnglish) "Redeem Now" else "立即兑换"
            }
        }
    }
    
    private fun showError(message: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "Error" else "错误")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
