/**
 * 管理后台路由
 * 查看用户、订单、订阅统计
 */

const express = require('express');
const router = express.Router();
const { User, Order } = require('../models');
const jwt = require('jsonwebtoken');

// 简单的管理员认证（生产环境应该用更安全的方案）
const adminAuth = async (req, res, next) => {
  const authHeader = req.headers.authorization;
  
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: '未授权' });
  }
  
  const token = authHeader.split(' ')[1];
  const adminSecret = process.env.ADMIN_SECRET || 'admin-secret-2026';
  
  try {
    const decoded = jwt.verify(token, adminSecret);
    if (!decoded.isAdmin) {
      return res.status(403).json({ error: '无权限' });
    }
    req.adminId = decoded.adminId;
    next();
  } catch (err) {
    return res.status(401).json({ error: '令牌无效' });
  }
};

/**
 * GET /api/admin/stats
 * 获取统计数据
 */
router.get('/stats', adminAuth, async (req, res) => {
  try {
    const totalUsers = await User.countDocuments();
    const activeSubscriptions = await User.countDocuments({ 
      'subscription.isActive': true,
      'subscription.endDate': { $gt: new Date() }
    });
    const totalOrders = await Order.countDocuments();
    const paidOrders = await Order.countDocuments({ status: 'paid' });
    
    // 收入统计（今日）
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    
    const todayRevenue = await Order.aggregate([
      { $match: { status: 'paid', paidAt: { $gte: today } } },
      { $group: { _id: null, total: { $sum: '$amount' } } }
    ]);
    
    // 订阅套餐分布
    const planDistribution = await User.aggregate([
      { 
        $match: { 
          'subscription.isActive': true,
          'subscription.endDate': { $gt: new Date() }
        }
      },
      { 
        $group: { 
          _id: '$subscription.plan', 
          count: { $sum: 1 } 
        }
      }
    ]);
    
    res.json({
      success: true,
      stats: {
        totalUsers,
        activeSubscriptions,
        totalOrders,
        paidOrders,
        todayRevenue: todayRevenue[0]?.total || 0,
        planDistribution: planDistribution.reduce((acc, item) => {
          acc[item._id] = item.count;
          return acc;
        }, {})
      }
    });
  } catch (err) {
    console.error('获取统计错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * GET /api/admin/users
 * 用户列表
 */
router.get('/users', adminAuth, async (req, res) => {
  try {
    const { page = 1, limit = 20, search } = req.query;
    
    const query = search ? {
      $or: [
        { deviceId: { $regex: search, $options: 'i' } },
        { email: { $regex: search, $options: 'i' } }
      ]
    } : {};
    
    const users = await User.find(query)
      .sort({ createdAt: -1 })
      .limit(limit * 1)
      .skip((page - 1) * limit)
      .select('-password');
    
    const count = await User.countDocuments(query);
    
    res.json({
      success: true,
      users: users.map(u => ({
        id: u._id,
        deviceId: u.deviceId,
        platform: u.platform,
        email: u.email,
        hasSubscription: u.hasActiveSubscription(),
        subscriptionPlan: u.subscription.plan,
        subscriptionEnd: u.subscription.endDate,
        totalRotations: u.totalRotations,
        createdAt: u.createdAt
      })),
      pagination: {
        total: count,
        page: parseInt(page),
        pages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('获取用户列表错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * GET /api/admin/orders
 * 订单列表
 */
router.get('/orders', adminAuth, async (req, res) => {
  try {
    const { page = 1, limit = 20, status, paymentProvider } = req.query;
    
    const query = {};
    if (status) query.status = status;
    if (paymentProvider) query.paymentProvider = paymentProvider;
    
    const orders = await Order.find(query)
      .sort({ createdAt: -1 })
      .limit(limit * 1)
      .skip((page - 1) * limit)
      .populate('userId', 'deviceId platform');
    
    const count = await Order.countDocuments(query);
    
    res.json({
      success: true,
      orders: orders.map(o => ({
        orderId: o.orderId,
        userId: o.userId?._id,
        deviceId: o.userId?.deviceId,
        planId: o.planId,
        paymentProvider: o.paymentProvider,
        amount: o.amount,
        status: o.status,
        paidAt: o.paidAt,
        createdAt: o.createdAt
      })),
      pagination: {
        total: count,
        page: parseInt(page),
        pages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('获取订单列表错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/admin/grant-subscription
 * 手动授予订阅（用于补偿或测试）
 */
router.post('/grant-subscription', adminAuth, async (req, res) => {
  try {
    const { userId, planId, durationDays } = req.body;
    
    if (!userId || !planId) {
      return res.status(400).json({ error: '参数错误' });
    }
    
    const user = await User.findById(userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }
    
    const days = durationDays || { weekly: 7, monthly: 30, yearly: 365 }[planId] || 30;
    const now = new Date();
    const endDate = new Date(now.getTime() + days * 24 * 60 * 60 * 1000);
    
    user.subscription.isActive = true;
    user.subscription.plan = planId;
    user.subscription.startDate = now;
    user.subscription.endDate = endDate;
    user.subscription.paymentProvider = 'admin';
    
    await user.save();
    
    console.log(`✅ 管理员授予订阅：用户${userId}, 套餐${planId}, ${days}天`);
    
    res.json({
      success: true,
      message: `已授予${days}天${planId}订阅`,
      subscription: {
        plan: planId,
        endDate: endDate
      }
    });
  } catch (err) {
    console.error('授予订阅错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

module.exports = router;
