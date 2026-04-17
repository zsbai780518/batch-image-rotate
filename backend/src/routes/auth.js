/**
 * 认证路由
 * 处理设备注册、登录、JWT 令牌
 */

const express = require('express');
const router = express.Router();
const jwt = require('jsonwebtoken');
const { User } = require('../models');
const { body, validationResult } = require('express-validator');

// 验证中间件
const validate = (req, res, next) => {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({ 
      error: '验证失败',
      details: errors.array()
    });
  }
  next();
};

/**
 * POST /api/auth/register
 * 设备注册/登录
 */
router.post('/register', [
  body('deviceId').notEmpty().trim(),
  body('platform').isIn(['android', 'ios'])
], async (req, res) => {
  try {
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
      return res.status(400).json({ error: '参数错误', details: errors.array() });
    }

    const { deviceId, platform, email, password } = req.body;

    // 查找或创建用户
    let user = await User.findOne({ deviceId, platform });
    
    if (!user) {
      // 创建新用户
      user = new User({
        deviceId,
        platform,
        email,
        password: password || undefined
      });
      await user.save();
      console.log(`新用户注册：${deviceId} (${platform})`);
    }

    // 生成 JWT 令牌
    const token = jwt.sign(
      { userId: user._id, deviceId: user.deviceId },
      process.env.JWT_SECRET,
      { expiresIn: process.env.JWT_EXPIRE || '30d' }
    );

    res.json({
      success: true,
      token,
      user: {
        id: user._id,
        deviceId: user.deviceId,
        platform: user.platform,
        hasSubscription: user.hasActiveSubscription(),
        subscriptionPlan: user.subscription.plan,
        subscriptionEnd: user.subscription.endDate,
        totalRotations: user.totalRotations
      }
    });
  } catch (err) {
    console.error('注册错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/auth/login
 * 邮箱密码登录（可选功能）
 */
router.post('/login', [
  body('email').isEmail(),
  body('password').notEmpty()
], validate, async (req, res) => {
  try {
    const { email, password } = req.body;

    const user = await User.findOne({ email }).select('+password');
    if (!user) {
      return res.status(401).json({ error: '邮箱或密码错误' });
    }

    const isMatch = await user.comparePassword(password);
    if (!isMatch) {
      return res.status(401).json({ error: '邮箱或密码错误' });
    }

    const token = jwt.sign(
      { userId: user._id, deviceId: user.deviceId },
      process.env.JWT_SECRET,
      { expiresIn: process.env.JWT_EXPIRE || '30d' }
    );

    res.json({
      success: true,
      token,
      user: {
        id: user._id,
        deviceId: user.deviceId,
        platform: user.platform,
        hasSubscription: user.hasActiveSubscription(),
        subscriptionPlan: user.subscription.plan,
        subscriptionEnd: user.subscription.endDate
      }
    });
  } catch (err) {
    console.error('登录错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * GET /api/auth/verify
 * 验证令牌有效性
 */
router.get('/verify', async (req, res) => {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ error: '未授权' });
    }

    const token = authHeader.split(' ')[1];
    const decoded = jwt.verify(token, process.env.JWT_SECRET);
    
    const user = await User.findById(decoded.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }

    res.json({
      valid: true,
      user: {
        id: user._id,
        deviceId: user.deviceId,
        platform: user.platform,
        hasSubscription: user.hasActiveSubscription(),
        subscriptionPlan: user.subscription.plan,
        subscriptionEnd: user.subscription.endDate
      }
    });
  } catch (err) {
    if (err.name === 'TokenExpiredError') {
      return res.status(401).json({ error: '令牌已过期' });
    }
    res.status(401).json({ error: '令牌无效' });
  }
});

module.exports = router;
