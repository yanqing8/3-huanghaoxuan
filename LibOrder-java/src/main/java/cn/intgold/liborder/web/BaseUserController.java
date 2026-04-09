package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseUserController {

    @Autowired
    protected JwtService jwtService;
    @Autowired
    protected AppProperties appProperties;

    protected String requireUser(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = null;
        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7).trim();
        }
        String openId = jwtService.parseUserOpenId(token);
        if (openId == null || openId.isBlank()) {
            throw new BizException("请先登录", ErrorCodes.DATA);
        }
        String pid = appProperties.getDefaultPid();
        String ip = request.getRemoteAddr();
        RequestContext.set(pid, openId, ip);
        return openId;
    }

    protected void clearContext() {
        RequestContext.clear();
    }
}
