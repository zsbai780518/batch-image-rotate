package com.rotate.batchimage

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.rotate.batchimage.api.PaymentApi
import com.rotate.batchimage.api.Result
import com.rotate.batchimage.model.CreateOrderResponse
import com.rotate.batchimage.model.SubscriptionPlans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "BatchRotate"
        const val DEBUG_MODE = true
    }

    private lateinit var tvSelectedCount: TextView
    private lateinit var rvImages: RecyclerView
    private lateinit var btnSelectImages: Button
    private lateinit var btnClearSelection: Button
    private lateinit var btnRotateLeft: Button
    private lateinit var btnRotateRight: Button
    private lateinit var btnRotate180: Button
    private lateinit var btnStartRotate: Button
    private lateinit var progressIndicator: ProgressBar
    private lateinit var tvStatus: TextView

    private val selectedImages = mutableListOf<ImageItem>()
    private var rotationAngle = 90
    
    // 使用次数追踪
    private var todayUseCount = 0
    private var lastResetDate = ""
    private val FREE_LIMIT = 3
    
    // 订阅状态
    private var isPremiumUser = false
    private var premiumEndDate: Long = 0
    
    private val imageAdapter = ImageAdapter { imageItem, isSelected ->
        if (isSelected) {
            if (!selectedImages.contains(imageItem)) {
                selectedImages.add(imageItem)
            }
        } else {
            selectedImages.remove(imageItem)
        }
        updateSelectedCount()
    }

    private val pickImagesLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        Log.d(TAG, "选择图片回调：${uris.size} 张")
        if (uris.isNotEmpty()) {
            processSelectedUris(uris)
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = getLanguage(newBase)
        val context = updateAppLanguage(newBase, lang)
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "=== 应用启动 ===")
        Log.d(TAG, "Android 版本：${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        Log.d(TAG, "应用版本：${BuildConfig.VERSION_NAME}")
        
        // 检查是否首次启动
        if (isFirstLaunch()) {
            showUserAgreementDialog()
        } else {
            initMainActivity()
        }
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
    
    private fun isFirstLaunch(): Boolean {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        return prefs.getBoolean("first_launch", true)
    }
    
    private fun setAgreementAccepted() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("first_launch", false).apply()
    }
    
    private fun initMainActivity() {
        try {
            val layoutId = resources.getIdentifier("activity_main", "layout", packageName)
            if (layoutId == 0) {
                Log.e(TAG, "找不到布局文件")
                setContentView(createFallbackLayout())
            } else {
                setContentView(layoutId)
            }
            
            initViews()
            initApp()
            updateLoginStatus() // 更新登录状态
            Log.d(TAG, "应用初始化成功")
        } catch (e: Exception) {
            Log.e(TAG, "应用初始化失败", e)
            Toast.makeText(this, "初始化失败：${e.message}", Toast.LENGTH_LONG).show()
            setContentView(createFallbackLayout())
        }
    }
    
    private fun updateLoginStatus() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val token = prefs.getString("auth_token", "")
        val layoutLoginStatus = findViewById<LinearLayout>(R.id.layoutLoginStatus)
        val tvLoginStatus = findViewById<TextView>(R.id.tvLoginStatus)
        val btnUser = findViewById<ImageView>(R.id.btnUser)
        
        if (token.isNullOrEmpty()) {
            // 未登录
            tvLoginStatus.text = if (isEnglish) "Not Logged In" else "未登录"
            tvLoginStatus.visibility = View.VISIBLE
            btnUser.visibility = View.GONE
            layoutLoginStatus.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
            }
        } else {
            // 已登录
            tvLoginStatus.visibility = View.GONE
            btnUser.visibility = View.VISIBLE
            layoutLoginStatus.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
            }
        }
    }
    
    private fun showUserAgreementDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_user_agreement, null)
        val tvAgreementContent = dialogView.findViewById<TextView>(R.id.tvAgreementContent)
        val btnExit = dialogView.findViewById<Button>(R.id.btnExit)
        val btnAgree = dialogView.findViewById<Button>(R.id.btnAgree)
        
        // 获取当前语言
        val lang = getCurrentLanguage()
        val isEnglish = lang == "en"
        
        // 设置用户协议内容
        val agreementText = if (isEnglish) {
            """
            |Welcome to Batch Image Rotate!
            |
            |Before using this app, please read and understand the following user agreement:
            |
            |【Services】
            |This app provides batch image rotation functionality with multiple rotation angle options.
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
            |【Privacy Protection】
            |1. This app processes images locally only, will not upload your photos
            |2. We only collect device information for statistics
            |3. Will not share your personal information with third parties
            |
            |【Disclaimer】
            |1. Not responsible for service interruptions due to force majeure
            |2. Not responsible for data loss due to user operation errors
            |
            |【Agreement Changes】
            |We reserve the right to modify this agreement at any time.
            |
            |---
            |
            |Click "Agree" to indicate that you have read and agree to the above terms.
            """.trimMargin()
        } else {
            """
            |欢迎使用批量图片旋转！
            |
            |在使用本应用前，请您仔细阅读并理解以下用户协议：
            |
            |【服务内容】
            |本应用提供批量图片旋转功能，支持多种旋转角度选择。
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
            |【隐私保护】
            |1. 本应用仅在本地处理图片，不会上传您的照片
            |2. 我们仅收集设备信息用于统计
            |3. 不会向第三方共享您的个人信息
            |
            |【免责声明】
            |1. 因不可抗力导致的服务中断，不承担责任
            |2. 用户操作失误导致的数据丢失，不承担责任
            |
            |【协议变更】
            |我们保留随时修改本协议的权利。
            |
            |---
            |
            |点击"同意"按钮表示您已阅读并同意以上条款。
            """.trimMargin()
        }
        
        tvAgreementContent.text = agreementText
        
        // 设置按钮文字
        if (isEnglish) {
            btnExit.text = "Exit"
            btnAgree.text = "Agree"
        }
        
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        btnExit.setOnClickListener {
            finish() // 退出应用
        }
        
        btnAgree.setOnClickListener {
            setAgreementAccepted()
            dialog.dismiss()
            initMainActivity()
        }
        
        dialog.show()
    }
    
    private fun getCurrentLanguage(): String {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        return prefs.getString("language", "zh") ?: "zh"
    }

    private fun createFallbackLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            addView(TextView(this@MainActivity).apply {
                text = "批量图片旋转"
                textSize = 24f
                setPadding(0, 0, 0, 32)
            })
            addView(Button(this@MainActivity).apply {
                text = "选择图片"
                setOnClickListener { pickImages() }
            })
        }
    }

    private fun initViews() {
        tvSelectedCount = findViewById(R.id.tvSelectedCount)
        rvImages = findViewById(R.id.rvImages)
        btnSelectImages = findViewById(R.id.btnSelectImages)
        btnClearSelection = findViewById(R.id.btnClearSelection)
        btnRotateLeft = findViewById(R.id.btnRotateLeft)
        btnRotateRight = findViewById(R.id.btnRotateRight)
        btnRotate180 = findViewById(R.id.btnRotate180)
        btnStartRotate = findViewById(R.id.btnStartRotate)
        progressIndicator = findViewById(R.id.progressIndicator)
        tvStatus = findViewById(R.id.tvStatus)
        
        // 设置多语言文本
        setupLanguageTexts()
        
        // 菜单按钮
        findViewById<ImageView>(R.id.btnMenu).setOnClickListener {
            openAboutPage()
        }
    }
    
    private var isEnglish: Boolean = false
    
    private fun setupLanguageTexts() {
        isEnglish = getLanguage(this) == "en"
        
        // 设置 Toolbar 标题
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val toolbarTitle = toolbar.findViewById<TextView>(R.id.tvToolbarTitle)
        toolbarTitle?.text = if (isEnglish) "Batch Image Rotate" else "批量图片旋转"
        
        // 标题
        findViewById<TextView>(R.id.tvSelectImageTitle).text = if (isEnglish) "Select Images" else "选择图片"
        findViewById<TextView>(R.id.tvSettingsTitle).text = if (isEnglish) "Settings" else "设置"
        findViewById<TextView>(R.id.tvRotateDirectionTitle).text = if (isEnglish) "Rotate Direction" else "旋转方向"
        
        // 设置选项
        findViewById<TextView>(R.id.tvSaveLocation).text = if (isEnglish) 
            "Save to original dir (✓ Off: save to original)" 
            else "保存在原目录 (✓ 关闭：保存在原目录)"
        findViewById<TextView>(R.id.tvDeleteOriginal).text = if (isEnglish)
            "Delete after rotate (⚠️ Cannot be recovered)"
            else "旋转后删除原图 (⚠️ 删除后不可恢复)"
        
        // 按钮文字
        btnSelectImages.text = if (isEnglish) "Select Images" else "选择图片"
        btnClearSelection.text = if (isEnglish) "Clear" else "清空"
        btnRotateLeft.text = if (isEnglish) "Left 90°" else "左转 90°"
        btnRotateRight.text = if (isEnglish) "Right 90°" else "右转 90°"
        btnRotate180.text = if (isEnglish) "180°" else "180°"
        btnStartRotate.text = if (isEnglish) "Start Rotate" else "开始旋转"
        
        // 状态文本
        tvStatus.text = if (isEnglish) "Ready" else "准备就绪"
        findViewById<TextView>(R.id.tvEmpty).text = if (isEnglish) "No images" else "暂无图片"
    }
    
    private fun openAboutPage() {
        val intent = Intent(this, AboutActivity::class.java)
        startActivity(intent)
    }

    private fun initApp() {
        setupRecyclerView()
        setupClickListeners()
        updateSelectedCount()
        loadUsageCount()
        loadSubscriptionStatus()
    }
    
    private fun setupRecyclerView() {
        rvImages.layoutManager = GridLayoutManager(this, 3)
        rvImages.adapter = imageAdapter
    }

    private fun setupClickListeners() {
        btnSelectImages.setOnClickListener { pickImages() }
        
        btnClearSelection.setOnClickListener {
            selectedImages.clear()
            imageAdapter.submitList(emptyList())
            updateSelectedCount()
            val isEnglish = getLanguage(this) == "en"
            Toast.makeText(this, if (isEnglish) "Cleared" else "已清空", Toast.LENGTH_SHORT).show()
        }
        
        btnRotateLeft.setOnClickListener {
            rotationAngle = -90
            highlightSelectedButton(btnRotateLeft)
        }
        
        btnRotateRight.setOnClickListener {
            rotationAngle = 90
            highlightSelectedButton(btnRotateRight)
        }
        
        btnRotate180.setOnClickListener {
            rotationAngle = 180
            highlightSelectedButton(btnRotate180)
        }
        
        btnStartRotate.setOnClickListener {
            val isEnglish = getLanguage(this) == "en"
            if (selectedImages.isEmpty()) {
                Toast.makeText(this, if (isEnglish) "Please select images first" else "请先选择图片", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (!canUseFeature()) {
                return@setOnClickListener
            }
            
            startBatchRotate()
        }
    }

    private fun highlightSelectedButton(selectedButton: Button) {
        listOf(btnRotateLeft, btnRotateRight, btnRotate180).forEach { btn ->
            if (btn == selectedButton) {
                // 选中的按钮：主题色背景，白色文字
                btn.setBackgroundColor(ContextCompat.getColor(this, R.color.primary))
                btn.setTextColor(ContextCompat.getColor(this, R.color.white))
            } else {
                // 未选中的按钮：浅灰色背景，主题色文字
                btn.setBackgroundColor(ContextCompat.getColor(this, R.color.text_secondary))
                btn.setTextColor(ContextCompat.getColor(this, R.color.primary))
            }
        }
    }

    private fun updateSelectedCount() {
        val count = selectedImages.size
        val isEnglish = getLanguage(this) == "en"
        
        val usageInfo = if (isPremiumUser && premiumEndDate > System.currentTimeMillis()) {
            val daysLeft = (premiumEndDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)
            if (isEnglish) "👑 $daysLeft days left | Unlimited" else "👑 会员剩余 $daysLeft 天 | 无限次"
        } else {
            if (isEnglish) "Today: $todayUseCount/$FREE_LIMIT free" else "今日：$todayUseCount/$FREE_LIMIT 免费"
        }
        
        tvSelectedCount.text = if (count == 0) {
            if (isEnglish) "Not selected | $usageInfo" else "未选择 | $usageInfo"
        } else {
            if (isEnglish) "Selected $count | $usageInfo" else "已选 $count 张 | $usageInfo"
        }
        btnStartRotate.isEnabled = count > 0
    }

    private fun loadUsageCount() {
        val prefs = getSharedPreferences("usage", MODE_PRIVATE)
        lastResetDate = prefs.getString("lastResetDate", "") ?: ""
        todayUseCount = prefs.getInt("todayUseCount", 0)
        
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (lastResetDate != today) {
            todayUseCount = 0
            lastResetDate = today
            saveUsageCount()
        }
    }
    
    private fun saveUsageCount() {
        getSharedPreferences("usage", MODE_PRIVATE).edit().apply {
            putString("lastResetDate", lastResetDate)
            putInt("todayUseCount", todayUseCount)
            apply()
        }
    }
    
    private fun incrementUsage() {
        todayUseCount++
        saveUsageCount()
    }
    
    private fun loadSubscriptionStatus() {
        val prefs = getSharedPreferences("subscription", MODE_PRIVATE)
        isPremiumUser = prefs.getBoolean("isPremium", false)
        premiumEndDate = prefs.getLong("premiumEndDate", 0)
        
        if (isPremiumUser && premiumEndDate > System.currentTimeMillis()) {
            Log.d(TAG, "付费用户，订阅有效")
        } else if (isPremiumUser) {
            isPremiumUser = false
        }
    }
    
    private fun saveSubscriptionStatus() {
        getSharedPreferences("subscription", MODE_PRIVATE).edit().apply {
            putBoolean("isPremium", isPremiumUser)
            putLong("premiumEndDate", premiumEndDate)
            apply()
        }
    }
    
    private fun canUseFeature(): Boolean {
        if (isPremiumUser && premiumEndDate > System.currentTimeMillis()) {
            return true
        }
        
        if (todayUseCount < FREE_LIMIT) {
            return true
        }
        
        showPaywallDialog()
        return false
    }
    
    private fun showPaywallDialog() {
        val isEnglish = getLanguage(this) == "en"
        
        if (isEnglish) {
            AlertDialog.Builder(this)
                .setTitle("Daily Free Limit Reached")
                .setMessage("You have used $FREE_LIMIT free rotations today.\n\nUpgrade to Premium for:\n• Unlimited rotations\n• No ads\n• HD output\n\nSubscription Plans:\n• Weekly: ¥9.9\n• Monthly: ¥19.9\n• Yearly: ¥39.9")
                .setPositiveButton("Weekly (¥9.9)") { _, _ -> startPayment("weekly") }
                .setNeutralButton("Monthly (¥19.9)") { _, _ -> startPayment("monthly") }
                .setNegativeButton("Yearly (¥39.9)") { _, _ -> startPayment("yearly") }
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("今日免费次数已用完")
                .setMessage("您今天已使用${FREE_LIMIT}次免费旋转。\n\n升级高级版享受：\n• 无限次旋转\n• 无广告\n• 高清输出\n\n订阅套餐：\n• 周卡：¥9.9\n• 月卡：¥19.9\n• 年卡：¥39.9")
                .setPositiveButton("周卡 (¥9.9)") { _, _ -> startPayment("weekly") }
                .setNeutralButton("月卡 (¥19.9)") { _, _ -> startPayment("monthly") }
                .setNegativeButton("年卡 (¥39.9)") { _, _ -> startPayment("yearly") }
                .show()
        }
    }
    
    private fun startPayment(planId: String) {
        val isEnglish = getLanguage(this) == "en"
        lifecycleScope.launch {
            val loadingDialog = AlertDialog.Builder(this@MainActivity)
                .setCancelable(false)
                .setTitle(if (isEnglish) "Loading Payment..." else "正在加载支付...")
                .setView(R.layout.dialog_loading)
                .create()
            
            try {
                loadingDialog.show()
                val deviceId = fetchDeviceId()
                val orderResult = PaymentApi.createOrder(planId, "wechat", deviceId)
                
                orderResult.onSuccess { order ->
                    loadingDialog.dismiss()
                    showPaymentMethodDialog(order, planId)
                }.onFailure { error ->
                    loadingDialog.dismiss()
                    val msg = if (isEnglish) "Failed to create order: ${error.message}" else "创建订单失败：${error.message}"
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                loadingDialog.dismiss()
                val msg = if (isEnglish) "Payment error: ${e.message}" else "支付错误：${e.message}"
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun showPaymentMethodDialog(order: CreateOrderResponse, planId: String) {
        val isEnglish = getLanguage(this) == "en"
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "Select Payment Method" else "选择支付方式")
            .setItems(if (isEnglish) arrayOf("WeChat Pay", "Alipay") else arrayOf("微信支付", "支付宝")) { _, which ->
                val provider = if (which == 0) "wechat" else "alipay"
                processPayment(order, provider, planId)
            }
            .show()
    }
    
    private fun processPayment(order: CreateOrderResponse, provider: String, planId: String) {
        val isEnglish = getLanguage(this) == "en"
        lifecycleScope.launch {
            try {
                val paymentName = if (provider == "wechat") {
                    if (isEnglish) "WeChat Pay" else "微信"
                } else {
                    if (isEnglish) "Alipay" else "支付宝"
                }
                Toast.makeText(this@MainActivity, if (isEnglish) "Opening $paymentName..." else "正在唤起$paymentName...", Toast.LENGTH_LONG).show()
                delay(2000)
                
                val result = PaymentApi.activateSubscription(order.orderId, provider)
                result.onSuccess {
                    Toast.makeText(this@MainActivity, if (isEnglish) "✅ Payment successful!" else "✅ 支付成功！", Toast.LENGTH_LONG).show()
                    isPremiumUser = true
                    premiumEndDate = System.currentTimeMillis() + it.subscription.daysRemaining * 24 * 60 * 60 * 1000
                    saveSubscriptionStatus()
                    updateSelectedCount()
                }.onFailure {
                    Toast.makeText(this@MainActivity, if (isEnglish) "Payment failed" else "支付失败", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, if (isEnglish) "Payment error: ${e.message}" else "支付错误：${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun fetchDeviceId(): String {
        val prefs = getSharedPreferences("device", MODE_PRIVATE)
        var deviceId = prefs.getString("deviceId", null)
        if (deviceId == null) {
            deviceId = "android_${System.currentTimeMillis()}_${(Math.random() * 10000).toInt()}"
            prefs.edit().putString("deviceId", deviceId).apply()
        }
        return deviceId
    }

    private fun pickImages() {
        try {
            pickImagesLauncher.launch("image/*")
        } catch (e: Exception) {
            Toast.makeText(this, "选择失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processSelectedUris(uris: List<Uri>) {
        lifecycleScope.launch {
            val newItems = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    try {
                        ImageItem(uri, uri.toString())
                    } catch (e: Exception) {
                        null
                    }
                }
            }
            
            selectedImages.addAll(newItems)
            imageAdapter.submitList(selectedImages.toList())
            updateSelectedCount()
            Toast.makeText(this@MainActivity, "已选择${newItems.size}张", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startBatchRotate() {
        progressIndicator.visibility = ProgressBar.VISIBLE
        tvStatus.text = "正在旋转..."
        btnStartRotate.isEnabled = false
        
        lifecycleScope.launch {
            try {
                val outputDir = getOutputDirectory()
                var successCount = 0
                var failCount = 0
                
                selectedImages.forEachIndexed { index, imageItem ->
                    try {
                        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                        val outputFile = File(outputDir, "rotated_${timestamp}_${index}.jpg")
                        
                        val result = ImageRotateUtil.rotateImage(
                            this@MainActivity,
                            imageItem.uri,
                            outputFile,
                            rotationAngle
                        )
                        
                        if (result.success) successCount++ else failCount++
                        
                        withContext(Dispatchers.Main) {
                            tvStatus.text = "已处理 ${index + 1}/${selectedImages.size}"
                        }
                    } catch (e: Exception) {
                        failCount++
                    }
                }
                
                withContext(Dispatchers.Main) {
                    progressIndicator.visibility = ProgressBar.GONE
                    btnStartRotate.isEnabled = true
                    incrementUsage()
                    
                    val remaining = if (isPremiumUser) "无限" else "${maxOf(0, FREE_LIMIT - todayUseCount)}"
                    val message = "完成！成功$successCount 张，失败$failCount 张\n剩余免费次数：$remaining"
                    tvStatus.text = message
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressIndicator.visibility = ProgressBar.GONE
                    btnStartRotate.isEnabled = true
                    Toast.makeText(this@MainActivity, "失败：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun getOutputDirectory(): File {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BatchRotate")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
}
