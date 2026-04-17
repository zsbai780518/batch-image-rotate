/**
 * 订阅管理路由
 * 创建订阅、取消订阅、查询状态
 */

const express = require('express');
const router = express.Router();
const jwt = require('jsonwebtoken');
const { User } = require('../models');

// 认证中间件
const auth = async (req, res, next) => {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ error: '未授权' });
    }

    const token = authHeader.split(' ')[1];
    const decoded = jwt.verify(token, process.env.JWT_SECRET);
    req.userId = decoded.userId;
    next();
  } catch (err) {
    res.status(401).json({ error: '令牌无效' });
  }
};

// 订阅套餐配置
const SUBSCRIPTION_PLANS = {
  weekly: {
    id: 'weekly',
    name: '周卡',
    price: 9.9,
    durationDays: 7,
    features: ['无限次旋转', '无广告', '高清输出']
  },
  monthly: {
    id: 'monthly',
    name: '月卡',
    price: 19.9,
    durationDays: 30,
    features: ['无限次旋转', '无广告', '高清输出', '优先支持']
  },
  yearly: {
    id: 'yearly',
    name: '年卡',
    price: 39.9,
    durationDays: 365,
    features: ['无限次旋转', '无广告', '高清输出', '优先支持', '云存储']
  }
};

/**
 * GET /api/subscriptions/plans
 * 获取订阅套餐列表
 */
router.get('/plans', (req, res) => {
  res.json({
    plans: Object.values(SUBSCRIPTION_PLANS),
    currency: 'CNY'
  });
});

/**
 * GET /api/subscriptions/status
 * 查询当前订阅状态
 */
router.get('/status', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    const hasSubscription = user.hasActiveSubscription();
    
    res.json({
      hasSubscription,
      isActive: user.subscription.isActive,
      plan: user.subscription.plan ? SUBSCRIPTION_PLANS[user.subscription.plan] : null,
      startDate: user.subscription.startDate,
      endDate: user.subscription.endDate,
      autoRenew: user.subscription.autoRenew,
      paymentProvider: user.subscription.paymentProvider,
      daysRemaining: hasSubscription 
        ? Math.ceil((user.subscription.endDate - new Date()) / (1000 * 60 * 60 * 24))
        : 0
    });
  } catch (err) {
    console.error('查询订阅状态错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/subscriptions/create
 * 创建订阅订单（用于微信/支付宝支付）
 */
router.post('/create', auth, async (req, res) => {
  try {
    const { planId, paymentProvider } = req.body;
    
    if (!SUBSCRIPTION_PLANS[planId]) {
      return res.status(400).json({ error: '无效的套餐' });
    }

    if (!['wechat', 'alipay', 'google', 'apple'].includes(paymentProvider)) {
      return res.status(400).json({ error: '不支持的支付方式' });
    }

    const plan = SUBSCRIPTION_PLANS[planId];
    const user = await User.findById(req.userId);
    
    // 生成订单号
    const orderId = `SUB_${Date.now()}_${user._id.toString().slice(-6)}`;
    
    // 创建订单记录
    const order = new Order({
      orderId,
      userId: user._id,
      planId,
      paymentProvider,
      amount: plan.price,
      status: 'pending',
      expiresAt: new Date(Date.now() + 30 * 60 * 1000) // 30 分钟有效
    });
    await order.save();
    
    console.log(`📝 订单创建：${orderId}, 用户${user._id}, 套餐${planId}, 金额¥${plan.price}`);
    
    // 返回支付参数
    res.json({
      success: true,
      orderId,
      plan: {
        id: plan.id,
        name: plan.name,
        price: plan.price,
        durationDays: plan.durationDays,
        features: plan.features
      },
      amount: plan.price,
      paymentProvider,
      paymentParams: {
        // 微信支付参数（生产环境需要调用微信统一下单 API）
        wechat: {
          appId: process.env.WECHAT_APP_ID,
          partnerId: process.env.WECHAT_MCH_ID,
          prepayId: 'wx_prepay_id_placeholder',
          package: 'Sign=WXPay',
          nonceStr: Date.now().toString(),
          timeStamp: Math.floor(Date.now() / 1000).toString(),
          sign: 'placeholder_sign'
        },
        // 支付宝参数（生产环境需要调用支付宝下单 API）
        alipay: {
          orderInfo: `app_id=${process.env.ALIPAY_APP_ID}&method=alipay.trade.app.pay&biz_content={"out_trade_no":"${orderId}","total_amount":${plan.price},"subject":"批量图片旋转${plan.name}"}`,
          orderId
        }
      },
      expiresAt: order.expiresAt
    });
  } catch (err) {
    console.error('❌ 创建订单错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/subscriptions/activate
 * 激活订阅（支付成功后调用）
 */
router.post('/activate', auth, async (req, res) => {
  try {
    const { orderId, paymentProvider, providerSubscriptionId } = req.body;
    
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    // TODO: 验证订单支付状态
    // 实际应该查询数据库中的订单记录，确认已支付
    
    const now = new Date();
    const planId = orderId.includes('weekly') ? 'weekly' : 
                   orderId.includes('yearly') ? 'yearly' : 'monthly';
    const plan = SUBSCRIPTION_PLANS[planId];
    
    // 如果是续费，在原有基础上叠加
    let endDate = now;
    if (user.hasActiveSubscription()) {
      endDate = user.subscription.endDate;
    }
    
    // 计算新的结束时间
    endDate.setDate(endDate.getDate() + plan.durationDays);
    
    // 更新订阅状态
    user.subscription.isActive = true;
    user.subscription.plan = planId;
    user.subscription.startDate = now;
    user.subscription.endDate = endDate;
    user.subscription.paymentProvider = paymentProvider;
    user.subscription.providerSubscriptionId = providerSubscriptionId;
    user.subscription.autoRenew = false; // 手动订阅，不自动续费
    
    await user.save();
    
    console.log(`订阅激活：用户${user._id}, 套餐${planId}, 结束时间${endDate}`);
    
    res.json({
      success: true,
      message: '订阅激活成功',
      subscription: {
        plan: plan,
        startDate: user.subscription.startDate,
        endDate: user.subscription.endDate,
        daysRemaining: Math.ceil((endDate - now) / (1000 * 60 * 60 * 24))
      }
    });
  } catch (err) {
    console.error('激活订阅错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/subscriptions/cancel
 * 取消订阅
 */
router.post('/cancel', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    // 取消自动续费（实际应该调用支付平台 API）
    user.subscription.autoRenew = false;
    await user.save();
    
    res.json({
      success: true,
      message: '已取消自动续费',
      accessUntil: user.subscription.endDate,
      note: '订阅期内仍可继续使用'
    });
  } catch (err) {
    console.error('取消订阅错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

module.exports = router;
