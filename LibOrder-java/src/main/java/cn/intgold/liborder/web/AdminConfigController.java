package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxSetup;
import cn.intgold.liborder.mapper.AxSetupMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
public class AdminConfigController extends BaseWebController {

    private final AxSetupMapper setupMapper;
    private final AppProperties appProperties;

    private static final String DEFAULT_CONFIG = """
            {"minDuration":30,"maxDuration":480,"advanceDays":7,"cancelBeforeMinutes":60,"paymentRequired":false,"paymentMethods":["现金","个人微信","个人支付宝","对公转账","未付","免单"],"announcement":"","address":"","phone":""}""";

    @GetMapping
    public CloudResult get(HttpServletRequest req) {
        requireAdmin(req);
        AxSetup setup = getSetup();
        String json = setup.getSetupConfig();
        if (json == null || json.isBlank()) {
            json = DEFAULT_CONFIG;
        }
        return CloudResult.ok(json);
    }

    @PostMapping
    public CloudResult save(@RequestBody String body, HttpServletRequest req) {
        requireAdmin(req);
        AxSetup setup = getSetup();
        setup.setSetupConfig(body);
        setup.setSetupEditTime(TimeUtil.nowMs());
        setupMapper.updateById(setup);
        audit(req, "admin", "admin", "系统配置", "更新系统配置");
        return CloudResult.ok();
    }

    private AxSetup getSetup() {
        return setupMapper.selectOne(
                new LambdaQueryWrapper<AxSetup>().eq(AxSetup::getPid, appProperties.getDefaultPid()));
    }
}
