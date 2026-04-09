package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.entity.AxAuditLog;
import cn.intgold.liborder.entity.AxUser;
import cn.intgold.liborder.mapper.AxAuditLogMapper;
import cn.intgold.liborder.mapper.AxUserMapper;
import cn.intgold.liborder.security.JwtService;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseWebController {

    @Autowired
    protected JwtService jwtService;
    @Autowired
    protected AxAuditLogMapper auditLogMapper;
    @Autowired
    protected AxUserMapper baseUserMapper;

    /** 根据 bookUserId（可能是 openId 或 id）查找用户 */
    protected AxUser findUserByBookUserId(String bookUserId) {
        if (bookUserId == null || bookUserId.isBlank()) return null;
        AxUser u = baseUserMapper.selectById(bookUserId);
        if (u != null) return u;
        return baseUserMapper.selectOne(
                new LambdaQueryWrapper<AxUser>().eq(AxUser::getUserMiniOpenid, bookUserId).last("LIMIT 1"));
    }

    /** 脱敏用户名 */
    protected String maskedUserName(AxUser u) {
        if (u == null || u.getUserName() == null || u.getUserName().isBlank()) return "匿名用户";
        String n = u.getUserName();
        return n.length() > 1 ? n.charAt(0) + "**" : n;
    }

    protected Claims requireWeb(HttpServletRequest req, String expectedRole) {
        String header = req.getHeader("Authorization");
        String token = null;
        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7).trim();
        }
        Claims claims = jwtService.parseWebToken(token);
        if (claims == null) {
            throw new BizException("请先登录", ErrorCodes.DATA);
        }
        String role = (String) claims.get("role");
        if (expectedRole != null && !expectedRole.equals(role)) {
            throw new BizException("无权限", ErrorCodes.DATA);
        }
        return claims;
    }

    protected String requireAdmin(HttpServletRequest req) {
        Claims c = requireWeb(req, "admin");
        return c.getSubject();
    }

    protected String requireMerchant(HttpServletRequest req) {
        Claims c = requireWeb(req, "merchant");
        return c.getSubject();
    }

    protected void audit(HttpServletRequest req, String operator, String role,
                         String module, String action) {
        AxAuditLog log = new AxAuditLog();
        log.setId(TimeUtil.makeId());
        log.setLogTime(TimeUtil.nowMs());
        log.setLogOperator(operator);
        log.setLogRole(role);
        log.setLogModule(module);
        log.setLogAction(action);
        log.setLogIp(req.getRemoteAddr());
        log.setLogResult("成功");
        auditLogMapper.insert(log);
    }
}
