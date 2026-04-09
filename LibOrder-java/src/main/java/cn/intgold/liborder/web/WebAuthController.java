package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxMerchant;
import cn.intgold.liborder.mapper.AxMerchantMapper;
import cn.intgold.liborder.security.JwtService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/web")
@RequiredArgsConstructor
public class WebAuthController {

    private final JwtService jwtService;
    private final AppProperties appProperties;
    private final AxMerchantMapper merchantMapper;

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    /**
     * POST /api/web/login
     * Body: { username, password, role: "admin"|"merchant" }
     */
    @PostMapping("/login")
    public CloudResult login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String role = body.get("role");
        if (username == null || password == null || role == null) {
            throw new BizException("参数不完整", ErrorCodes.DATA);
        }

        if ("admin".equals(role)) {
            return loginAdmin(username, password);
        } else if ("merchant".equals(role)) {
            return loginMerchant(username, password);
        } else {
            throw new BizException("无效的角色", ErrorCodes.DATA);
        }
    }

    /**
     * POST /api/web/change-password
     * Body: { oldPassword, newPassword }
     */
    @PostMapping("/change-password")
    public CloudResult changePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String tokenStr = null;
        if (header != null && header.startsWith("Bearer ")) {
            tokenStr = header.substring(7).trim();
        }
        Claims claims = jwtService.parseWebToken(tokenStr);
        if (claims == null) {
            throw new BizException("请先登录", ErrorCodes.DATA);
        }

        String role = (String) claims.get("role");
        String subject = claims.getSubject();
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (oldPwd == null || newPwd == null || newPwd.length() < 6) {
            throw new BizException("新密码至少6位", ErrorCodes.DATA);
        }

        if ("admin".equals(role)) {
            if (!oldPwd.equals(appProperties.getAdminPassword())) {
                throw new BizException("原密码错误");
            }
            // admin password lives in config; for now just validate
            throw new BizException("系统管理员密码请在服务器配置中修改");
        } else {
            AxMerchant m = merchantMapper.selectById(subject);
            if (m == null) throw new BizException("账号不存在");
            if (!ENCODER.matches(oldPwd, m.getMerchantPassword())) {
                throw new BizException("原密码错误");
            }
            m.setMerchantPassword(ENCODER.encode(newPwd));
            m.setMustChangePwd(0);
            m.setMerchantEditTime(System.currentTimeMillis());
            merchantMapper.updateById(m);
        }
        return CloudResult.ok();
    }

    private CloudResult loginAdmin(String username, String password) {
        if (!appProperties.getAdminName().equals(username)) {
            throw new BizException("账号或密码错误");
        }
        if (!appProperties.getAdminPassword().equals(password)) {
            throw new BizException("账号或密码错误");
        }
        String token = jwtService.createWebToken("admin", "admin");
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("role", "admin");
        data.put("username", username);
        return CloudResult.ok(data);
    }

    private CloudResult loginMerchant(String username, String password) {
        AxMerchant m = merchantMapper.selectOne(
                new LambdaQueryWrapper<AxMerchant>()
                        .eq(AxMerchant::getMerchantAccount, username));
        if (m == null) {
            throw new BizException("账号或密码错误");
        }
        if (!ENCODER.matches(password, m.getMerchantPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (m.getMerchantStatus() != null && m.getMerchantStatus() == 0) {
            throw new BizException("账号已被冻结，请联系管理员");
        }
        String token = jwtService.createWebToken(m.getId(), "merchant");
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("role", "merchant");
        data.put("username", m.getMerchantName());
        data.put("mustChangePwd", m.getMustChangePwd() != null && m.getMustChangePwd() == 1);
        return CloudResult.ok(data);
    }
}
