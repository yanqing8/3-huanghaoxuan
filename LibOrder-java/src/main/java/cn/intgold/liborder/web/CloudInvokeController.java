package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.service.CloudFacade;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CloudInvokeController {

    private final CloudFacade cloudFacade;

    @PostMapping("/cloud/invoke")
    public CloudResult invoke(@RequestBody InvokeBody body, HttpServletRequest req) {
        if (body == null || body.getRoute() == null) {
            return CloudResult.dataError("route 不能为空");
        }
        String ip = clientIp(req);
        Object data = cloudFacade.dispatch(body.getRoute(), body.getToken(), body.getPID(),
                body.getParams() == null ? Map.of() : body.getParams(), ip);
        if (data == null) {
            return CloudResult.ok();
        }
        return CloudResult.ok(data);
    }

    private static String clientIp(HttpServletRequest req) {
        String x = req.getHeader("X-Forwarded-For");
        if (x != null && !x.isBlank()) {
            return x.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    @Data
    public static class InvokeBody {
        private String route;
        private String token;
        private String PID;
        private Map<String, Object> params = new HashMap<>();
    }
}
