package com.rotate.batchimage.model

/**
 * 支付相关数据模型
 */

data class SubscriptionPlan(
    val id: String,
    val name: String,
    val price: Double,
    val durationDays: Int,
    val features: List<String>
)

data class CreateOrderRequest(
    val planId: String,
    val paymentProvider: String,
    val deviceId: String
)

data class CreateOrderResponse(
    val success: Boolean,
    val orderId: String,
    val plan: SubscriptionPlan,
    val amount: Double,
    val paymentParams: PaymentParams,
    val expiresAt: String
)

data class PaymentParams(
    val wechat: WechatParams?,
    val alipay: AlipayParams?
)

data class WechatParams(
    val appId: String,
    val partnerId: String,
    val prepayId: String,
    val packageStr: String,
    val nonceStr: String,
    val timeStamp: String,
    val sign: String
)

data class AlipayParams(
    val orderInfo: String,
    val orderId: String
)

data class ActivateSubscriptionRequest(
    val orderId: String,
    val paymentProvider: String,
    val providerSubscriptionId: String?
)

data class ActivateSubscriptionResponse(
    val success: Boolean,
    val message: String,
    val subscription: SubscriptionInfo
)

data class SubscriptionInfo(
    val plan: SubscriptionPlan,
    val startDate: String,
    val endDate: String,
    val daysRemaining: Int
)

// 订阅套餐常量
object SubscriptionPlans {
    val WEEKLY = SubscriptionPlan(
        id = "weekly",
        name = "周卡",
        price = 9.9,
        durationDays = 7,
        features = listOf("无限次旋转", "无广告", "高清输出")
    )
    
    val MONTHLY = SubscriptionPlan(
        id = "monthly",
        name = "月卡",
        price = 19.9,
        durationDays = 30,
        features = listOf("无限次旋转", "无广告", "高清输出", "优先支持")
    )
    
    val YEARLY = SubscriptionPlan(
        id = "yearly",
        name = "年卡",
        price = 39.9,
        durationDays = 365,
        features = listOf("无限次旋转", "无广告", "高清输出", "优先支持", "云存储")
    )
    
    fun getAll() = listOf(WEEKLY, MONTHLY, YEARLY)
}
