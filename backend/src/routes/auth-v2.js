/**
 * 认证路由 v2 - 支持微信、手机号登录
 */

const express = require('express');
const router = express.Router();
const jwt = require('jsonwebtoken');
const axios = require('axios');
const { User } = require('../models');

/**
 * POST /api/v2/auth/wechat-login
 * 微信登录/注册
 */
router.post('/wechat-login', async (req, res) => {
  try {
    const { code, userInfo } = req.body;
    
    if (!code) {
      return res.status(400).json({ 
        success: false,
        error: '缺少微信授权码' 
      });
    }
    
    // 调用微信 API 获取 OpenID
    // 注意：实际部署时需要替换为真实的 AppID 和 AppSecret
    const appId = process.env.WECHAT_APP_ID || 'test_app_id';
    const appSecret = process.env.WECHAT_APP_SECRET || 'test_app_secret';
    
    let openId = '';
    
    // 如果是测试环境，使用模拟数据
    if (process.env.NODE_ENV === 'development') {
      openId = `test_openid_${Date.now()}`;
    } else {
      // 生产环境调用微信 API
      const tokenUrl = `https://api.weixin.qq.com/sns/oauth2/access_token?appid=${appId}&secret=${appSecret}&code=${code}&grant_type=authorization_code`;
      const tokenResponse = await axios.get(tokenUrl);
      
      if (tokenResponse.data.errcode) {
        return res.status(400).json({ 
          success: false,
          error: '微信授权失败' 
        });
      }
      
      openId = tokenResponse.data.openid;
    }
    
    // 查找或创建用户
    let user = await User.findOne({ wechatOpenId: openId });
    
    if (!user) {
      // 创建新用户
      user = new User({
        deviceId: `wechat_${openId}`,
        platform: 'android',
        loginType: 'wechat',
        wechatOpenId: openId,
        nickname: userInfo?.nickname || '微信用户',
        avatar: userInfo?.avatar || ''
      });
      
      await user.save();
      console.log(`✅ 微信用户注册：${user._id}`);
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
        loginType: user.loginType,
        nickname: user.nickname,
        avatar: user.avatar,
        hasSubscription: user.hasActiveSubscription(),
        subscriptionPlan: user.subscription.plan,
        subscriptionEnd: user.subscription.endDate,
        totalRotations: user.totalRotations,
        referralBonusCount: user.referralBonusCount
      },
      isNewUser: !user.createdAt || (new Date() - user.createdAt) < 60000
    });
    
  } catch (err) {
    console.error('❌ 微信登录错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

/**
 * POST /api/v2/auth/phone-login
 * 手机号登录/注册
 */
router.post('/phone-login', async (req, res) => {
  try {
    const { phone, verifyCode, password } = req.body;
    
    if (!phone || !/^[1][3-9][0-9]{9}$/.test(phone)) {
      return res.status(400).json({ 
        success: false,
        error: '请输入正确的手机号' 
      });
    }
    
    // 验证短信验证码（实际应该调用短信服务验证）
    if (!verifyCode) {
      return res.status(400).json({ 
        success: false,
        error: '请输入验证码' 
      });
    }
    
    // TODO: 这里应该验证短信验证码
    // const isValid = await verifySmsCode(phone, verifyCode);
    // if (!isValid) { ... }
    
    // 查找或创建用户
    let user = await User.findOne({ phone }).select('+password');
    
    if (!user) {
      // 创建新用户
      const bcrypt = require('bcryptjs');
      const salt = await bcrypt.genSalt(10);
      const hashedPassword = await bcrypt.hash(password || phone.slice(-6), salt);
      
      user = new User({
        deviceId: `phone_${phone}`,
        platform: 'android',
        loginType: 'phone',
        phone,
        password: hashedPassword
      });
      
      await user.save();
      console.log(`✅ 手机号用户注册：${user._id}`);
    } else {
      // 如果已有密码，验证密码
      if (user.password && password) {
        const bcrypt = require('bcryptjs');
        const isMatch = await bcrypt.compare(password, user.password);
        if (!isMatch) {
          return res.status(401).json({ 
            success: false,
            error: '密码错误' 
          });
        }
      }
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
        loginType: user.loginType,
        phone: user.phone,
        hasSubscription: user.hasActiveSubscription(),
        subscriptionPlan: user.subscription.plan,
        subscriptionEnd: user.subscription.endDate,
        totalRotations: user.totalRotations,
        referralBonusCount: user.referralBonusCount
      },
      isNewUser: !user.createdAt || (new Date() - user.createdAt) < 60000
    });
    
  } catch (err) {
    console.error('❌ 手机号登录错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

/**
 * POST /api/v2/auth/send-sms
 * 发送短信验证码
 */
router.post('/send-sms', async (req, res) => {
  try {
    const { phone } = req.body;
    
    if (!phone || !/^[1][3-9][0-9]{9}$/.test(phone)) {
      return res.status(400).json({ 
        success: false,
        error: '请输入正确的手机号' 
      });
    }
    
    // 生成 6 位验证码
    const verifyCode = Math.floor(100000 + Math.random() * 900000).toString();
    
    // TODO: 调用短信服务发送验证码
    // await sendSms(phone, `您的验证码是：${verifyCode}`);
    
    // 测试环境直接返回验证码
    if (process.env.NODE_ENV === 'development') {
      console.log(`📱 短信验证码 [${phone}]: ${verifyCode}`);
    }
    
    // 将验证码存储到 Redis（5 分钟有效期）
    // await redis.setex(`sms:${phone}`, 300, verifyCode);
    
    res.json({
      success: true,
      message: '验证码已发送',
      expiresInSeconds: 300
    });
    
  } catch (err) {
    console.error('❌ 发送短信错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

/**
 * POST /api/v2/auth/referral
 * 绑定推荐人
 */
router.post('/referral', async (req, res) => {
  try {
    const { userId, referrerCode } = req.body;
    
    if (!userId || !referrerCode) {
      return res.status(400).json({ 
        success: false,
        error: '参数错误' 
      });
    }
    
    // 查找推荐人
    const referrer = await User.findOne({ 
      $or: [
        { deviceId: referrerCode },
        { phone: referrerCode },
        { wechatOpenId: referrerCode }
      ]
    });
    
    if (!referrer) {
      return res.status(404).json({ 
        success: false,
        error: '推荐人不存在' 
      });
    }
    
    // 查找当前用户
    const user = await User.findById(userId);
    if (!user) {
      return res.status(404).json({ 
        success: false,
        error: '用户不存在' 
      });
    }
    
    // 检查是否已经绑定过推荐人
    if (user.referrerId) {
      return res.status(400).json({ 
        success: false,
        error: '已绑定过推荐人' 
      });
    }
    
    // 不能推荐自己
    if (referrer._id.toString() === userId) {
      return res.status(400).json({ 
        success: false,
        error: '不能推荐自己' 
      });
    }
    
    // 绑定推荐人
    user.referrerId = referrer._id;
    await user.save();
    
    // 给推荐人奖励 3 次免费使用
    referrer.referralBonusCount += 3;
    await referrer.save();
    
    console.log(`✅ 推荐绑定成功：用户${user._id} 推荐人${referrer._id}, 奖励 3 次`);
    
    res.json({
      success: true,
      message: '绑定成功',
      referrer: {
        id: referrer._id,
        nickname: referrer.nickname || referrer.phone || '微信用户'
      },
      bonus: 3
    });
    
  } catch (err) {
    console.error('❌ 绑定推荐人错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

/**
 * GET /api/v2/auth/user/:id
 * 获取用户信息（用于生成分享码）
 */
router.get('/user/:id', async (req, res) => {
  try {
    const { id } = req.params;
    
    const user = await User.findById(id).select('deviceId phone wechatOpenId nickname avatar');
    
    if (!user) {
      return res.status(404).json({ 
        success: false,
        error: '用户不存在' 
      });
    }
    
    // 生成分享码（使用 deviceId 或手机号）
    const shareCode = user.phone || user.deviceId;
    
    res.json({
      success: true,
      user: {
        id: user._id,
        nickname: user.nickname || '微信用户',
        avatar: user.avatar,
        shareCode
      }
    });
    
  } catch (err) {
    console.error('❌ 获取用户信息错误:', err);
    res.status(500).json({ 
      success: false,
      error: '服务器错误' 
    });
  }
});

module.exports = router;
