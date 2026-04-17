/**
 * 后台卡密管理路由
 */

const express = require('express');
const router = express.Router();
const { CardKey } = require('../models');
const { adminAuth } = require('./admin');

/**
 * GET /api/admin/cardkeys
 * 获取卡密列表
 */
router.get('/', adminAuth, async (req, res) => {
  try {
    const { page = 1, limit = 20, status, type } = req.query;
    
    const query = {};
    if (status) query.status = status;
    if (type) query.type = type;
    
    const cardKeys = await CardKey.find(query)
      .sort({ createdAt: -1 })
      .limit(limit * 1)
      .skip((page - 1) * limit)
      .populate('usedBy', 'deviceId platform');
    
    const count = await CardKey.countDocuments(query);
    
    res.json({
      success: true,
      cardKeys: cardKeys.map(card => ({
        id: card._id,
        code: card.code,
        type: card.type,
        status: card.status,
        durationDays: card.durationDays,
        usedBy: card.usedBy,
        usedAt: card.usedAt,
        createdAt: card.createdAt,
        expiresAt: card.expiresAt,
        note: card.note
      })),
      pagination: {
        total: count,
        page: parseInt(page),
        pages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('获取卡密列表错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/admin/cardkeys/generate
 * 批量生成卡密
 */
router.post('/generate', adminAuth, async (req, res) => {
  try {
    const { type, count, note, expiresDays } = req.body;
    
    if (!type || !count) {
      return res.status(400).json({ error: '参数错误' });
    }
    
    if (!['weekly', 'monthly', 'yearly'].includes(type)) {
      return res.status(400).json({ error: '无效的卡密类型' });
    }
    
    if (count < 1 || count > 1000) {
      return res.status(400).json({ error: '生成数量必须在 1-1000 之间' });
    }
    
    // 批量生成卡密
    const cards = await CardKey.generateBatch(type, count, note);
    
    // 如果设置了过期时间
    if (expiresDays && expiresDays > 0) {
      const expiresAt = new Date();
      expiresAt.setDate(expiresAt.getDate() + expiresDays);
      
      await CardKey.updateMany(
        { _id: { $in: cards.map(c => c._id) } },
        { $set: { expiresAt } }
      );
    }
    
    // 返回生成的卡密列表
    const generatedCards = await CardKey.find({ 
      _id: { $in: cards.map(c => c._id) } 
    }).select('-usedBy');
    
    console.log(`✅ 管理员生成卡密：${count}张，类型${type}, 备注${note || ''}`);
    
    res.json({
      success: true,
      message: `成功生成${count}张卡密`,
      cards: generatedCards.map(card => ({
        code: card.code,
        type: card.type,
        durationDays: card.durationDays,
        expiresAt: card.expiresAt,
        note: card.note
      })),
      stats: {
        total: count,
        type: type,
        expiresAt: expiresDays ? new Date(Date.now() + expiresDays * 24 * 60 * 60 * 1000) : null
      }
    });
    
  } catch (err) {
    console.error('生成卡密错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/admin/cardkeys/:id/expire
 * 使卡密过期
 */
router.post('/:id/expire', adminAuth, async (req, res) => {
  try {
    const { id } = req.params;
    
    const cardKey = await CardKey.findById(id);
    if (!cardKey) {
      return res.status(404).json({ error: '卡密不存在' });
    }
    
    cardKey.status = 'expired';
    cardKey.expiresAt = new Date();
    await cardKey.save();
    
    console.log(`✅ 管理员使卡密过期：${cardKey.code}`);
    
    res.json({
      success: true,
      message: '卡密已过期'
    });
    
  } catch (err) {
    console.error('使卡密过期错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * DELETE /api/admin/cardkeys/:id
 * 删除卡密
 */
router.delete('/:id', adminAuth, async (req, res) => {
  try {
    const { id } = req.params;
    
    const cardKey = await CardKey.findByIdAndDelete(id);
    if (!cardKey) {
      return res.status(404).json({ error: '卡密不存在' });
    }
    
    console.log(`✅ 管理员删除卡密：${cardKey.code}`);
    
    res.json({
      success: true,
      message: '卡密已删除'
    });
    
  } catch (err) {
    console.error('删除卡密错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * GET /api/admin/cardkeys/stats
 * 获取卡密统计
 */
router.get('/stats', adminAuth, async (req, res) => {
  try {
    const total = await CardKey.countDocuments();
    const active = await CardKey.countDocuments({ status: 'active' });
    const used = await CardKey.countDocuments({ status: 'used' });
    const expired = await CardKey.countDocuments({ status: 'expired' });
    
    // 按类型统计
    const byType = await CardKey.aggregate([
      {
        $group: {
          _id: '$type',
          count: { $sum: 1 }
        }
      }
    ]);
    
    // 近期使用统计（最近 7 天）
    const sevenDaysAgo = new Date();
    sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);
    
    const recentUsed = await CardKey.countDocuments({
      status: 'used',
      usedAt: { $gte: sevenDaysAgo }
    });
    
    res.json({
      success: true,
      stats: {
        total,
        active,
        used,
        expired,
        recentUsed,
        byType: byType.reduce((acc, item) => {
          acc[item._id] = item.count;
          return acc;
        }, {})
      }
    });
    
  } catch (err) {
    console.error('获取卡密统计错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

/**
 * POST /api/admin/cardkeys/export
 * 导出卡密
 */
router.post('/export', adminAuth, async (req, res) => {
  try {
    const { status, type } = req.body;
    
    const query = {};
    if (status) query.status = status;
    if (type) query.type = type;
    
    const cardKeys = await CardKey.find(query)
      .select('code type status durationDays usedAt createdAt expiresAt note')
      .sort({ createdAt: -1 });
    
    // 生成 CSV 格式
    const csvHeader = '卡密，类型，状态，天数，使用时间，创建时间，过期时间，备注';
    const csvRows = cardKeys.map(card => {
      return `"${card.code}","${card.type}","${card.status}",${card.durationDays},"${card.usedAt || ''}","${card.createdAt}","${card.expiresAt || ''}","${card.note || ''}"`;
    });
    
    const csv = [csvHeader, ...csvRows].join('\n');
    
    res.setHeader('Content-Type', 'text/csv');
    res.setHeader('Content-Disposition', 'attachment; filename=cardkeys.csv');
    res.send(csv);
    
  } catch (err) {
    console.error('导出卡密错误:', err);
    res.status(500).json({ error: '服务器错误' });
  }
});

module.exports = router;
