/**
 * 认证中间件
 */

const jwt = require('jsonwebtoken');

module.exports = {
  // 验证 JWT 令牌
  verifyToken: async (req, res, next) => {
    try {
      const authHeader = req.headers.authorization;
      
      if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({ 
          success: false,
          error: '未授权，请重新登录' 
        });
      }

      const token = authHeader.split(' ')[1];
      const decoded = jwt.verify(token, process.env.JWT_SECRET);
      
      req.userId = decoded.userId;
      req.deviceId = decoded.deviceId;
      
      next();
    } catch (err) {
      if (err.name === 'TokenExpiredError') {
        return res.status(401).json({ 
          success: false,
          error: '令牌已过期，请重新登录' 
        });
      }
      
      return res.status(401).json({ 
        success: false,
        error: '令牌无效' 
      });
    }
  },
  
  // 可选认证（不强制登录）
  optionalAuth: async (req, res, next) => {
    try {
      const authHeader = req.headers.authorization;
      
      if (authHeader && authHeader.startsWith('Bearer ')) {
        const token = authHeader.split(' ')[1];
        const decoded = jwt.verify(token, process.env.JWT_SECRET);
        req.userId = decoded.userId;
        req.deviceId = decoded.deviceId;
      }
      
      next();
    } catch (err) {
      // 令牌无效但不阻止请求
      next();
    }
  }
};
