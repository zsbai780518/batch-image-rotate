/**
 * 支付回调路由
 * 处理微信、支付宝、Google Play、Apple 的支付通知
 */

const express = require('express');
const router = express.Router();
const { User, Order } = require('../models');
const crypto = require('crypto');

/**
 * POST /api/payment/wechat/notify
 * 微信支付回调
 */
router.post('/wechat/notify', async (req, res) => {
  try {
    console.log('📱 收到微信支付回调');
    
    // 验证微信签名
    const isValid = verifyWechatSignature(req.body, req.headers);
    if (!isValid) {
      console.error('❌ 微信签名验证失败');
      return res.status(400).send('<xml><return_code><![CDATA[FAIL]]></return_code></xml>');
    }
    
    const { out_trade_no, transaction_id, total_amount, trade_state } = req.body;
    
    if (trade_state === 'SUCCESS') {
      // 查找订单
      const order = await Order.findOne({ orderId: out_trade_no });
      
      if (order && order.status === 'pending') {
        // 更新订单状态
        await order.markAsPaid(transaction_id);
        
        // 激活用户订阅
        const user = await User.findById(order.userId);
        if (user) {
          await activateUserSubscription(user, order.planId, 'wechat', order.orderId);
          console.log(`✅ 微信订阅激活：用户${user._id}, 套餐${order.planId}`);
        }
      }
    }
    
    // 返回成功响应（微信要求特定格式）
    res.send('<xml><return_code><![CDATA[SUCCESS]]></return_code></xml>');
  } catch (err) {
    console.error('❌ 微信支付回调错误:', err);
    res.status(500).send('<xml><return_code><![CDATA[FAIL]]></return_code></xml>');
  }
});

/**
 * POST /api/payment/alipay/notify
 * 支付宝支付回调
 */
router.post('/alipay/notify', async (req, res) => {
  try {
    console.log('📱 收到支付宝支付回调');
    
    // 验证支付宝签名
    const isValid = verifyAlipaySignature(req.body);
    if (!isValid) {
      console.error('❌ 支付宝签名验证失败');
      return res.status(400).send('fail');
    }
    
    const { out_trade_no, trade_no, total_amount, trade_status } = req.body;
    
    if (trade_status === 'TRADE_SUCCESS') {
      // 查找订单
      const order = await Order.findOne({ orderId: out_trade_no });
      
      if (order && order.status === 'pending') {
        await order.markAsPaid(trade_no);
        
        // 激活用户订阅
        const user = await User.findById(order.userId);
        if (user) {
          await activateUserSubscription(user, order.planId, 'alipay', order.orderId);
          console.log(`✅ 支付宝订阅激活：用户${user._id}, 套餐${order.planId}`);
        }
      }
    }
    
    res.send('success');
  } catch (err) {
    console.error('❌ 支付宝支付回调错误:', err);
    res.status(500).send('fail');
  }
});

/**
 * POST /api/payment/google/verify
 * 验证 Google Play 订阅
 */
router.post('/google/verify', async (req, res) => {
  try {
    const { userId, purchaseToken, productId } = req.body;
    
    console.log(`📱 验证 Google Play 订阅：userId=${userId}, product=${productId}`);
    
    // TODO: 调用 Google Play Developer API 验证购买
    // const subscription = await googlePlayApi.subscriptions.get({
    //   packageName: process.env.GOOGLE_PLAY_PACKAGE_NAME,
    //   subscriptionId: productId,
    //   token: purchaseToken
    // });
    
    // 模拟验证（生产环境需要真实验证）
    const isValid = true;
    
    if (isValid) {
      const user = await User.findById(userId);
      if (user) {
        const planId = productId.includes('weekly') ? 'weekly' : 
                       productId.includes('yearly') ? 'yearly' : 'monthly';
        
        await activateUserSubscription(user, planId, 'google', purchaseToken);
        console.log(`✅ Google Play 订阅激活：用户${userId}`);
      }
    }
    
    res.json({ success: isValid });
  } catch (err) {
    console.error('❌ Google Play 验证错误:', err);
    res.status(500).json({ success: false, error: '验证失败' });
  }
});

/**
 * POST /api/payment/apple/verify
 * 验证 Apple In-App Purchase
 */
router.post('/apple/verify', async (req, res) => {
  try {
    const { userId, receiptData } = req.body;
    
    console.log(`📱 验证 Apple IAP：userId=${userId}`);
    
    // TODO: 调用 Apple Verify Receipt API
    // const response = await axios.post('https://buy.itunes.apple.com/verifyReceipt', {
    //   'receipt-data': receiptData,
    //   password: process.env.APPLE_SHARED_SECRET
    // });
    
    // 模拟验证（生产环境需要真实验证）
    const isValid = true;
    
    if (isValid) {
      const user = await User.findById(userId);
      if (user) {
        // 从收据中解析订阅信息
        await activateUserSubscription(user, 'monthly', 'apple', receiptData);
        console.log(`✅ Apple IAP 订阅激活：用户${userId}`);
      }
    }
    
    res.json({ success: isValid });
  } catch (err) {
    console.error('❌ Apple IAP 验证错误:', err);
    res.status(500).json({ success: false, error: '验证失败' });
  }
});

/**
 * 激活用户订阅
 */
async function activateUserSubscription(user, planId, paymentProvider, providerSubscriptionId) {
  const SUBSCRIPTION_PLANS = {
    weekly: { durationDays: 7 },
    monthly: { durationDays: 30 },
    yearly: { durationDays: 365 }
  };
  
  const plan = SUBSCRIPTION_PLANS[planId];
  if (!plan) throw new Error('无效的套餐');
  
  const now = new Date();
  let endDate = now;
  
  // 如果是续费，在原有基础上叠加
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
  user.subscription.autoRenew = false;
  
  await user.save();
}

// 辅助函数：验证微信签名
function verifyWechatSignature(data, headers) {
  // TODO: 实现微信签名验证逻辑
  // 生产环境需要实现完整的签名验证
  return true;
}

// 辅助函数：验证支付宝签名
function verifyAlipaySignature(data) {
  // TODO: 实现支付宝签名验证逻辑
  // 生产环境需要实现完整的签名验证
  return true;
}

module.exports = router;
