/**
 * 使用次数管理路由
 * 检查免费次数、记录使用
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

/**
 * GET /api/usage/check
 * 检查今日使用状态和剩余免费次数
 */
router.get('/check', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    // 检查订阅状态
    const hasSubscription = user.hasActiveSubscription();
    
    // 计算今日已用次数
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    
    const todayUsage = user.usageHistory.find(record => {
      const recordDate = new Date(record.date);
      recordDate.setHours(0, 0, 0, 0);
      return recordDate.getTime() === today.getTime();
    });
    
    const usedCount = todayUsage ? todayUsage.count : 0;
    const freeLimit = 3;
    const remainingFree = hasSubscription ? Infinity : Math.max(0, freeLimit - usedCount);
    
    res.json({
      hasSubscription,
      subscriptionPlan: user.subscription.plan,
      subscriptionEnd: user.subscription.endDate,
      todayUsed: usedCount,
      freeLimit,
      remainingFree: remainingFree === Infinity ? 'unlimited' : remainingFree,
      canUse: hasSubscription || remainingFree > 0,
      totalRotations: user.totalRotations
    });
  } catch (err) {
    console.error('检查使用状态错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/usage/record
 * 记录一次使用
 */
router.post('/record', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    // 检查是否可以使用
    const hasSubscription = user.hasActiveSubscription();
    
    if (!hasSubscription) {
      // 检查免费次数
      if (!user.hasFreeUsesToday()) {
        return res.status(403).json({ 
          error: '今日免费次数已用完',
          code: 'FREE_LIMIT_EXCEEDED',
          upgradeRequired: true
        });
      }
    }

    // 记录使用
    user.recordUsage();
    await user.save();

    res.json({
      success: true,
      message: '使用记录成功',
      remainingFree: hasSubscription ? 'unlimited' : Math.max(0, 3 - (user.usageHistory.find(
        r => new Date(r.date).setHours(0,0,0,0) === new Date().setHours(0,0,0,0)
      )?.count || 0))
    });
  } catch (err) {
    console.error('记录使用错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * GET /api/usage/history
 * 获取使用历史
 */
router.get('/history', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    res.json({
      totalRotations: user.totalRotations,
      history: user.usageHistory.sort((a, b) => b.date - a.date).slice(0, 30) // 最近 30 天
    });
  } catch (err) {
    console.error('获取历史错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

module.exports = router;
