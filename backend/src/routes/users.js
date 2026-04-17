/**
 * 用户信息路由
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
 * GET /api/users/me
 * 获取当前用户信息
 */
router.get('/me', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    res.json({
      id: user._id,
      deviceId: user.deviceId,
      platform: user.platform,
      email: user.email,
      subscription: {
        isActive: user.hasActiveSubscription(),
        plan: user.subscription.plan,
        endDate: user.subscription.endDate,
        autoRenew: user.subscription.autoRenew
      },
      usage: {
        totalRotations: user.totalRotations,
        todayUsed: user.usageHistory.find(
          r => new Date(r.date).setHours(0,0,0,0) === new Date().setHours(0,0,0,0)
        )?.count || 0
      },
      createdAt: user.createdAt
    });
  } catch (err) {
    console.error('获取用户信息错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * PUT /api/users/me
 * 更新用户信息
 */
router.put('/me', auth, async (req, res) => {
  try {
    const user = await User.findById(req.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    const { email } = req.body;
    if (email) {
      user.email = email;
    }

    await user.save();

    res.json({
      success: true,
      message: '更新成功'
    });
  } catch (err) {
    console.error('更新用户信息错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

module.exports = router;
