/**
 * 卡密模型
 */

const mongoose = require('mongoose');

const cardKeySchema = new mongoose.Schema({
  // 卡密代码
  code: {
    type: String,
    required: true,
    unique: true,
    uppercase: true,
    trim: true
  },
  
  // 卡密类型
  type: {
    type: String,
    enum: ['weekly', 'monthly', 'yearly'],
    required: true
  },
  
  // 卡密状态
  status: {
    type: String,
    enum: ['active', 'used', 'expired'],
    default: 'active'
  },
  
  // 使用用户
  usedBy: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    default: null
  },
  
  // 使用时间
  usedAt: {
    type: Date,
    default: null
  },
  
  // 有效期（天）
  durationDays: {
    type: Number,
    required: true
  },
  
  // 创建时间
  createdAt: {
    type: Date,
    default: Date.now
  },
  
  // 过期时间
  expiresAt: {
    type: Date,
    default: null
  },
  
  // 备注
  note: {
    type: String,
    default: ''
  }
});

// 索引
cardKeySchema.index({ code: 1 });
cardKeySchema.index({ status: 1 });
cardKeySchema.index({ type: 1 });

// 生成随机卡密
cardKeySchema.statics.generateCode = function(length = 16) {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; // 去掉易混淆字符
  let result = '';
  for (let i = 0; i < length; i++) {
    if (i > 0 && i % 4 === 0) {
      result += '-';
    }
    result += chars.charAt(Math.floor(Math.random() * chars.length));
  }
  return result;
};

// 批量生成卡密
cardKeySchema.statics.generateBatch = async function(type, count, note = '') {
  const durationMap = {
    weekly: 7,
    monthly: 30,
    yearly: 365
  };
  
  const cards = [];
  const existingCodes = new Set();
  
  // 获取现有卡密
  const existing = await this.find({}).select('code');
  existing.forEach(card => existingCodes.add(card.code));
  
  for (let i = 0; i < count; i++) {
    let code;
    do {
      code = this.generateCode();
    } while (existingCodes.has(code));
    
    existingCodes.add(code);
    
    cards.push({
      code,
      type,
      durationDays: durationMap[type],
      note: note ? `${note} - 批次${i + 1}` : ''
    });
  }
  
  return await this.insertMany(cards);
};

module.exports = mongoose.model('CardKey', cardKeySchema);
