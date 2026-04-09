package cn.intgold.liborder.wx;

import cn.intgold.liborder.config.AppProperties;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WxMaClient {

    private final AppProperties appProperties;

    public String code2Session(String code) {
        if (!appProperties.wxConfigured()) {
            return null;
        }
        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appProperties.getWx().getAppId()
                + "&secret=" + appProperties.getWx().getAppSecret()
                + "&js_code=" + code
                + "&grant_type=authorization_code";
        String body = HttpUtil.get(url, 8000);
        JSONObject o = JSONUtil.parseObj(body);
        if (o.containsKey("errcode") && o.getInt("errcode", 0) != 0) {
            return null;
        }
        return o.getStr("openid");
    }

    /**
     * 新版手机号：code 由前端 button 获取
     */
    public String getPhoneNumber(String code) {
        if (!appProperties.wxConfigured()) {
            return null;
        }
        String token = getAccessToken();
        if (token == null) {
            return null;
        }
        String url = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=" + token;
        String body = HttpUtil.post(url, "{\"code\":\"" + code + "\"}", 8000);
        JSONObject o = JSONUtil.parseObj(body);
        if (o.getInt("errcode", -1) != 0) {
            return null;
        }
        JSONObject info = o.getJSONObject("phone_info");
        return info != null ? info.getStr("phoneNumber") : null;
    }

    private String getAccessToken() {
        String url = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid="
                + appProperties.getWx().getAppId()
                + "&secret=" + appProperties.getWx().getAppSecret();
        String body = HttpUtil.get(url, 8000);
        JSONObject o = JSONUtil.parseObj(body);
        return o.getStr("access_token");
    }
}
