/**
 * 订单模型
 */

const mongoose = require('mongoose');

const orderSchema = new mongoose.Schema({
  // 订单号
  orderId: {
    type: String,
    required: true,
    unique: true,
    index: true
  },
  
  // 用户 ID
  userId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    required: true
  },
  
  // 订阅套餐
  planId: {
    type: String,
    enum: ['weekly', 'monthly', 'yearly'],
    required: true
  },
  
  // 支付平台
  paymentProvider: {
    type: String,
    enum: ['wechat', 'alipay', 'google', 'apple'],
    required: true
  },
  
  // 金额
  amount: {
    type: Number,
    required: true
  },
  
  // 订单状态
  status: {
    type: String,
    enum: ['pending', 'paid', 'failed', 'refunded'],
    default: 'pending'
  },
  
  // 第三方支付信息
  thirdPartyInfo: {
    // 微信/支付宝交易号
    transactionId: String,
    // Google/Apple 订单 ID
    providerOrderId: String,
    // 订阅 ID（用于续费）
    subscriptionId: String,
    // 原始收据数据（Apple）
    receiptData: String
  },
  
  // 支付时间
  paidAt: Date,
  
  // 过期时间（未支付订单）
  expiresAt: {
    type: Date,
    default: () => new Date(Date.now() + 30 * 60 * 1000) // 30 分钟
  },
  
  // 创建时间
  createdAt: {
    type: Date,
    default: Date.now
  }
});

// 索引
orderSchema.index({ userId: 1, createdAt: -1 });
orderSchema.index({ status: 1, expiresAt: 1 });

// 检查订单是否过期
orderSchema.methods.isExpired = function() {
  return this.status === 'pending' && new Date() > this.expiresAt;
};

// 标记为已支付
orderSchema.methods.markAsPaid = function(transactionId) {
  this.status = 'paid';
  this.paidAt = new Date();
  if (transactionId) {
    this.thirdPartyInfo.transactionId = transactionId;
  }
  return this.save();
};

// 标记为失败
orderSchema.methods.markAsFailed = function() {
  this.status = 'failed';
  return this.save();
};

module.exports = mongoose.model('Order', orderSchema);
