package cn.intgold.liborder.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String jwtSecret = "change-me";
    private int jwtUserExpireDays = 14;
    private String adminName = "admin";
    private String adminPassword = "123456";
    private int adminTokenExpireSeconds = 7200;
    private String defaultPid = "A00";
    private String fileUploadDir = "uploads";
    private String publicBaseUrl = "http://127.0.0.1:8080";
    private Wx wx = new Wx();

    @Data
    public static class Wx {
        private String appId = "";
        private String appSecret = "";
    }

    public boolean wxConfigured() {
        return wx.getAppId() != null && !wx.getAppId().isBlank()
                && wx.getAppSecret() != null && !wx.getAppSecret().isBlank();
    }
}
