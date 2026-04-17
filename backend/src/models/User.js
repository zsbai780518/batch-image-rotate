/**
 * 用户模型
 */

const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

const userSchema = new mongoose.Schema({
  // 用户标识（设备 ID 或第三方登录 ID）
  deviceId: {
    type: String,
    required: true,
    index: true
  },
  
  // 平台：android, ios
  platform: {
    type: String,
    enum: ['android', 'ios'],
    required: true
  },
  
  // 登录方式：device, wechat, phone
  loginType: {
    type: String,
    enum: ['device', 'wechat', 'phone'],
    default: 'device'
  },
  
  // 微信 OpenID
  wechatOpenId: {
    type: String,
    sparse: true,
    unique: true
  },
  
  // 手机号
  phone: {
    type: String,
    sparse: true,
    unique: true,
    match: /^1[3-9]\d{9}$/
  },
  
  // 邮箱（可选，用于账号找回）
  email: {
    type: String,
    sparse: true,
    lowercase: true,
    trim: true
  },
  
  // 密码（仅当使用手机号登录时）
  password: {
    type: String,
    select: false
  },
  
  // 推荐人 ID
  referrerId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    default: null
  },
  
  // 推荐奖励次数
  referralBonusCount: {
    type: Number,
    default: 0
  },
  
  // 订阅状态
  subscription: {
    isActive: { type: Boolean, default: false },
    plan: { 
      type: String, 
      enum: ['weekly', 'monthly', 'yearly', null],
      default: null
    },
    startDate: Date,
    endDate: Date,
    autoRenew: { type: Boolean, default: false },
    // 第三方订阅 ID（Apple/Google）
    providerSubscriptionId: String,
    // 支付平台：wechat, alipay, google, apple
    paymentProvider: {
      type: String,
      enum: ['wechat', 'alipay', 'google', 'apple', null]
    }
  },
  
  // 使用记录
  usageHistory: [{
    date: { type: Date, default: Date.now },
    count: { type: Number, default: 0 }
  }],
  
  // 总使用次数统计
  totalRotations: {
    type: Number,
    default: 0
  },
  
  // 账号状态
  status: {
    type: String,
    enum: ['active', 'banned', 'deleted'],
    default: 'active'
  },
  
  // 创建和更新时间
  createdAt: { type: Date, default: Date.now },
  updatedAt: { type: Date, default: Date.now }
});

// 索引
userSchema.index({ createdAt: -1 });
userSchema.index({ 'subscription.endDate': 1 });

// 密码加密钩子
userSchema.pre('save', async function(next) {
  if (!this.isModified('password')) return next();
  
  try {
    const salt = await bcrypt.genSalt(10);
    this.password = await bcrypt.hash(this.password, salt);
    next();
  } catch (err) {
    next(err);
  }
});

// 密码验证方法
userSchema.methods.comparePassword = async function(candidatePassword) {
  return await bcrypt.compare(candidatePassword, this.password);
};

// 检查今日是否还有免费次数
userSchema.methods.hasFreeUsesToday = function() {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  
  const todayUsage = this.usageHistory.find(
    record => {
      const recordDate = new Date(record.date);
      recordDate.setHours(0, 0, 0, 0);
      return recordDate.getTime() === today.getTime();
    }
  );
  
  const usedCount = todayUsage ? todayUsage.count : 0;
  return usedCount < 3; // 每天 3 次免费
};

// 记录使用次数
userSchema.methods.recordUsage = function() {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  
  const todayIndex = this.usageHistory.findIndex(
    record => {
      const recordDate = new Date(record.date);
      recordDate.setHours(0, 0, 0, 0);
      return recordDate.getTime() === today.getTime();
    }
  );
  
  if (todayIndex > -1) {
    this.usageHistory[todayIndex].count += 1;
  } else {
    this.usageHistory.push({ date: today, count: 1 });
  }
  
  this.totalRotations += 1;
  
  // 保留最近 90 天的使用记录
  const ninetyDaysAgo = new Date();
  ninetyDaysAgo.setDate(ninetyDaysAgo.getDate() - 90);
  this.usageHistory = this.usageHistory.filter(
    record => record.date >= ninetyDaysAgo
  );
};

// 检查订阅是否有效
userSchema.methods.hasActiveSubscription = function() {
  if (!this.subscription.isActive) return false;
  if (!this.subscription.endDate) return false;
  return new Date() < this.subscription.endDate;
};

module.exports = mongoose.model('User', userSchema);
