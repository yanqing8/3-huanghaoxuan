package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.security.JwtService;
import cn.intgold.liborder.service.UserEnsureService;
import cn.intgold.liborder.wx.WxMaClient;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtService jwtService;
    private final WxMaClient wxMaClient;
    private final AppProperties appProperties;
    private final UserEnsureService userEnsureService;

    @PostMapping("/wx-login")
    public CloudResult wxLogin(@RequestBody WxLoginReq req) {
        if (req == null || req.getCode() == null || req.getCode().isBlank()) {
            return CloudResult.dataError("缺少 code");
        }
        String openId = wxMaClient.code2Session(req.getCode());
        if (openId == null || openId.isBlank()) {
            return CloudResult.logic("微信登录失败，请检查 app.wx.app-id / app-secret 配置");
        }
        userEnsureService.ensureWxUser(openId);
        String token = jwtService.createUserToken(openId);
        return CloudResult.ok(Map.of("token", token));
    }

    /**
     * 本地调试：未配置微信时可用任意 openId 换 JWT
     */
    @PostMapping("/dev-login")
    public CloudResult devLogin(@RequestBody DevLoginReq req) {
        if (appProperties.wxConfigured()) {
            return CloudResult.logic("已配置微信，请使用 wx-login");
        }
        String openId = req != null && req.getOpenId() != null ? req.getOpenId() : "dev-openid";
        userEnsureService.ensureWxUser(openId);
        String token = jwtService.createUserToken(openId);
        return CloudResult.ok(Map.of("token", token));
    }

    @Data
    public static class WxLoginReq {
        private String code;
    }

    @Data
    public static class DevLoginReq {
        private String openId;
    }
}
