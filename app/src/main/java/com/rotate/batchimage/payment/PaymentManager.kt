package com.rotate.batchimage.payment

import android.app.Activity
import android.content.Context
import android.util.Log
import com.alipay.sdk.app.PayTask
import com.rotate.batchimage.BuildConfig
import com.rotate.batchimage.api.ApiClient
import com.rotate.batchimage.api.ActivateSubscriptionRequest
import com.rotate.batchimage.model.AlipayParams
import com.rotate.batchimage.model.CreateOrderRequest
import com.tencent.mm.opensdk.constants.ConstantsAPI
import com.tencent.mm.opensdk.modelpay.PayReq
import com.tencent.mm.opensdk.openapi.IWXAPI
import com.tencent.mm.opensdk.openapi.WXAPIFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 支付管理器
 * 统一管理微信、支付宝、Google Play 支付
 */

class PaymentManager private constructor(private val context: Context) {
    
    companion object {
        private const val TAG = "PaymentManager"
        
        @Volatile
        private var instance: PaymentManager? = null
        
        fun getInstance(context: Context): PaymentManager {
            return instance ?: synchronized(this) {
                instance ?: PaymentManager(context.applicationContext).also { instance = it }
            }
        }
    }
    
    // 微信支付 API
    private val wxApi: IWXAPI by lazy {
        WXAPIFactory.createWXAPI(context, BuildConfig.WECHAT_APP_ID).apply {
            registerApp(BuildConfig.WECHAT_APP_ID)
        }
    }
    
    /**
     * 发起微信支付
     */
    suspend fun payWithWechat(planId: String, activity: Activity): PaymentResult = withContext(Dispatchers.IO) {
        try {
            val apiService = ApiClient.getService()
            val token = ApiClient.getToken() ?: return@withContext PaymentResult.Error("未登录")
            
            // 1. 创建订单
            val orderResponse = apiService.createOrder(
                "Bearer $token",
                CreateOrderRequest(planId, "wechat")
            )
            
            if (!orderResponse.isSuccessful) {
                return@withContext PaymentResult.Error("创建订单失败")
            }
            
            val order = orderResponse.body() ?: return@withContext PaymentResult.Error("订单数据为空")
            
            // 2. 调用微信支付 SDK
            val wechatParams = order.paymentParams.wechat 
                ?: return@withContext PaymentResult.Error("微信支付参数缺失")
            
            val request = PayReq().apply {
                appId = wechatParams.appId
                partnerId = wechatParams.partnerId
                prepayId = wechatParams.prepayId
                packageValue = wechatParams.packageStr
                nonceStr = wechatParams.nonceStr
                timeStamp = wechatParams.timeStamp
                sign = "TODO" // 需要从服务端获取签名
            }
            
            val success = wxApi.sendReq(request)
            
            if (success) {
                // 等待支付回调（在 onActivityResult 中处理）
                PaymentResult.Pending(order.orderId)
            } else {
                PaymentResult.Error("唤起微信支付失败")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "微信支付错误", e)
            PaymentResult.Error(e.message ?: "未知错误")
        }
    }
    
    /**
     * 发起支付宝支付
     */
    suspend fun payWithAlipay(planId: String, activity: Activity): PaymentResult = withContext(Dispatchers.IO) {
        try {
            val apiService = ApiClient.getService()
            val token = ApiClient.getToken() ?: return@withContext PaymentResult.Error("未登录")
            
            // 1. 创建订单
            val orderResponse = apiService.createOrder(
                "Bearer $token",
                CreateOrderRequest(planId, "alipay")
            )
            
            if (!orderResponse.isSuccessful) {
                return@withContext PaymentResult.Error("创建订单失败")
            }
            
            val order = orderResponse.body() ?: return@withContext PaymentResult.Error("订单数据为空")
            
            // 2. 调用支付宝 SDK
            val alipayParams = order.paymentParams.alipay
                ?: return@withContext PaymentResult.Error("支付宝支付参数缺失")
            
            val orderInfo = buildOrderInfo(alipayParams)
            
            val payTask = PayTask(activity)
            val result = payTask.pay(orderInfo, true)
            
            // 3. 解析支付结果
            parseAlipayResult(result, order.orderId)
            
        } catch (e: Exception) {
            Log.e(TAG, "支付宝支付错误", e)
            PaymentResult.Error(e.message ?: "未知错误")
        }
    }
    
    /**
     * 构建支付宝订单信息
     */
    private fun buildOrderInfo(params: AlipayParams): String {
        // 支付宝订单格式：key="value"&key2="value2"
        return buildString {
            append("app_id=\"${BuildConfig.ALIPAY_APP_ID}\"&")
            append("method=\"alipay.trade.app.pay\"&")
            append("format=\"JSON\"&")
            append("charset=\"utf-8\"&")
            append("sign_type=\"RSA2\"&")
            append("timestamp=\"${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}\"&")
            append("version=\"1.0\"&")
            append("biz_content=\"{\\\"out_trade_no\\\":\\\"${params.orderId}\\\",")
            append("\\\"total_amount\\\":${params.amount},")
            append("\\\"subject\\\":\\\"${params.subject}\\\",")
            append("\\\"body\\\":\\\"${params.body}\\\"}\"")
        }
    }
    
    /**
     * 解析支付宝支付结果
     */
    private fun parseAlipayResult(result: Map<String, String>, orderId: String): PaymentResult {
        val resultStatus = result["resultStatus"]
        
        return when (resultStatus) {
            "9000" -> {
                // 支付成功，激活订阅
                activateSubscription(orderId, "alipay")
            }
            "8000" -> PaymentResult.Pending(orderId) // 处理中
            "4000" -> PaymentResult.Error("订单支付失败")
            "5000" -> PaymentResult.Error("重复支付")
            "6001" -> PaymentResult.Error("用户取消支付")
            "6002" -> PaymentResult.Error("网络连接出错")
            else -> PaymentResult.Error("支付结果未知：$resultStatus")
        }
    }
    
    /**
     * 激活订阅
     */
    private suspend fun activateSubscription(orderId: String, provider: String): PaymentResult {
        return try {
            val apiService = ApiClient.getService()
            val token = ApiClient.getToken() ?: return PaymentResult.Error("未登录")
            
            val response = apiService.activateSubscription(
                "Bearer $token",
                ActivateSubscriptionRequest(orderId, provider, null)
            )
            
            if (response.isSuccessful && response.body()?.success == true) {
                PaymentResult.Success
            } else {
                PaymentResult.Error("激活订阅失败")
            }
        } catch (e: Exception) {
            Log.e(TAG, "激活订阅错误", e)
            PaymentResult.Error(e.message ?: "未知错误")
        }
    }
    
    /**
     * 处理微信支付回调
     */
    fun handleWechatResult(requestCode: Int, resultCode: Int, data: android.content.Intent?): PaymentResult {
        if (requestCode == 1001) { // 微信支付请求码
            return when (resultCode) {
                Activity.RESULT_OK -> {
                    // 需要从微信回调中获取订单号
                    // 这里简化处理，实际应该查询服务端订单状态
                    PaymentResult.Success
                }
                Activity.RESULT_CANCELED -> PaymentResult.Error("用户取消支付")
                else -> PaymentResult.Error("支付失败")
            }
        }
        return PaymentResult.Error("未知请求")
    }
}

/**
 * 支付结果
 */
sealed class PaymentResult {
    object Success : PaymentResult()
    data class Pending(val orderId: String) : PaymentResult()
    data class Error(val message: String) : PaymentResult()
}
