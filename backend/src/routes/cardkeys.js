/**
 * 卡密兑换路由
 */

const express = require('express');
const router = express.Router();
const { User, CardKey } = require('../models');
const { verifyToken } = require('../middleware/auth');

/**
 * POST /api/cardkeys/redeem
 * 兑换卡密
 */
router.post('/redeem', verifyToken, async (req, res) => {
  try {
    const { code } = req.body;
    
    if (!code) {
      return res.status(400).json({ 
        success: false,
        error: '请输入卡密' 
      });
    }
    
    // 查找卡密
    const cardKey = await CardKey.findOne({ 
      code: code.toUpperCase().trim() 
    });
    
    if (!cardKey) {
      return res.status(404).json({ 
        success: false,
        error: '无效的卡密' 
      });
    }
    
    // 检查卡密状态
    if (cardKey.status !== 'active') {
      if (cardKey.status === 'used') {
        return res.status(400).json({ 
          success: false,
          error: '该卡密已被使用' 
        });
      }
      if (cardKey.status === 'expired') {
        return res.status(400).json({ 
          success: false,
          error: '该卡密已过期' 
        });
      }
    }
    
    // 检查是否过期
    if (cardKey.expiresAt && new Date() > cardKey.expiresAt) {
      cardKey.status = 'expired';
      await cardKey.save();
      return res.status(400).json({ 
        success: false,
        error: '该卡密已过期' 
      });
    }
    
    // 获取用户
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ 
        success: false,
        error: '用户不存在' 
      });
    }
    
    // 激活订阅
    const now = new Date();
    let endDate = now;
    
    // 如果已有订阅，在原有基础上叠加
    if (user.hasActiveSubscription()) {
      endDate = user.subscription.endDate;
    }
    
    // 计算新的结束时间
    endDate.setDate(endDate.getDate() + cardKey.durationDays);
    
    // 更新用户订阅状态
    user.subscription.isActive = true;
    user.subscription.plan = cardKey.type;
    user.subscription.startDate = now;
    user.subscription.endDate = endDate;
    user.subscription.paymentProvider = 'cardkey';
    user.subscription.providerSubscriptionId = cardKey.code;
    
    await user.save();
    
    // 更新卡密状态
    cardKey.status = 'used';
    cardKey.usedBy = user._id;
    cardKey.usedAt = now;
    await cardKey.save();
    
    console.log(`✅ 卡密兑换成功：${cardKey.code}, 用户${user._id}, 套餐${cardKey.type}, ${cardKey.durationDays}天`);
    
    res.json({
      success: true,
      message: '兑换成功',
      subscription: {
        type: cardKey.type,
        durationDays: cardKey.durationDays,
        endDate: endDate,
        daysRemaining: Math.ceil((endDate - now) / (24 * 60 * 60 * 1000))
      }
    });
    
  } catch (err) {
    console.error('❌ 卡密兑换错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

/**
 * GET /api/cardkeys/check
 * 检查卡密（仅验证，不兑换）
 */
router.get('/check', verifyToken, async (req, res) => {
  try {
    const { code } = req.query;
    
    if (!code) {
      return res.status(400).json({ 
        success: false,
        error: '请输入卡密' 
      });
    }
    
    const cardKey = await CardKey.findOne({ 
      code: code.toUpperCase().trim() 
    }).select('-usedBy');
    
    if (!cardKey) {
      return res.status(404).json({ 
        success: false,
        error: '无效的卡密' 
      });
    }
    
    // 检查是否过期
    const isExpired = cardKey.expiresAt && new Date() > cardKey.expiresAt;
    
    res.json({
      success: true,
      cardKey: {
        type: cardKey.type,
        status: isExpired ? 'expired' : cardKey.status,
        durationDays: cardKey.durationDays,
        expiresAt: cardKey.expiresAt,
        createdAt: cardKey.createdAt
      }
    });
    
  } catch (err) {
    console.error('❌ 检查卡密错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

module.exports = router;
