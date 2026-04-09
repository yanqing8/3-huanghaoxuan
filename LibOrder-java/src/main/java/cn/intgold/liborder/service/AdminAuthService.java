package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxAdmin;
import cn.intgold.liborder.entity.AxLog;
import cn.intgold.liborder.mapper.AxAdminMapper;
import cn.intgold.liborder.mapper.AxLogMapper;
import cn.intgold.liborder.util.TimeUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AxAdminMapper adminMapper;
    private final AxLogMapper logMapper;
    private final AppProperties appProperties;

    public AxAdmin requireAdmin(String token) {
        if (token == null || token.isBlank()) {
            throw new BizException("管理员不存在", ErrorCodes.ADMIN_ERROR);
        }
        long minTime = TimeUtil.nowMs() - appProperties.getAdminTokenExpireSeconds() * 1000L;
        AxAdmin admin = adminMapper.selectOne(new LambdaQueryWrapper<AxAdmin>()
                .eq(AxAdmin::getPid, RequestContext.pid())
                .eq(AxAdmin::getAdminToken, token)
                .gt(AxAdmin::getAdminTokenTime, minTime)
                .eq(AxAdmin::getAdminStatus, 1));
        if (admin == null) {
            throw new BizException("管理员不存在", ErrorCodes.ADMIN_ERROR);
        }
        return admin;
    }

    public AxAdmin requireSuperAdmin(String token) {
        AxAdmin a = requireAdmin(token);
        if (a.getAdminType() == null || a.getAdminType() != 1) {
            throw new BizException("超级管理员不存在", ErrorCodes.ADMIN_ERROR);
        }
        return a;
    }

    public Map<String, Object> adminLogin(String name, String pwd) {
        if (!appProperties.getAdminName().equals(name) || !appProperties.getAdminPassword().equals(pwd)) {
            throw new BizException("管理员账号或密码不正确");
        }
        AxAdmin admin = adminMapper.selectOne(new LambdaQueryWrapper<AxAdmin>()
                .eq(AxAdmin::getPid, RequestContext.pid())
                .eq(AxAdmin::getAdminStatus, 1)
                .last("LIMIT 1"));
        if (admin == null) {
            throw new BizException("管理员不存在");
        }
        String token = RandomUtil.randomString(32);
        long now = TimeUtil.nowMs();
        adminMapper.update(null, new LambdaUpdateWrapper<AxAdmin>()
                .eq(AxAdmin::getId, admin.getId())
                .set(AxAdmin::getAdminToken, token)
                .set(AxAdmin::getAdminTokenTime, now)
                .set(AxAdmin::getAdminLoginTime, now)
                .set(AxAdmin::getAdminLoginCnt, admin.getAdminLoginCnt() + 1));

        insertLog("登录了系统", admin.getAdminId(), admin.getAdminName(), 99);

        String last = admin.getAdminLoginTime() == null || admin.getAdminLoginTime() == 0
                ? "尚未登录"
                : TimeUtil.timestamp2Time(admin.getAdminLoginTime(), "Y-M-D h:m");
        Map<String, Object> ret = new LinkedHashMap<>();
        ret.put("token", token);
        ret.put("name", admin.getAdminName());
        ret.put("type", admin.getAdminType());
        ret.put("last", last);
        ret.put("cnt", admin.getAdminLoginCnt() + 1);
        return ret;
    }

    public void insertLog(String content, String adminId, String adminName, int type) {
        AxLog log = new AxLog();
        String id = TimeUtil.makeId();
        log.setId(id);
        log.setPid(RequestContext.pid());
        log.setLogId(id);
        log.setLogContent(content);
        log.setLogAdminId(adminId);
        log.setLogAdminName(adminName);
        log.setLogType(type);
        log.setLogAddTime(TimeUtil.nowMs());
        logMapper.insert(log);
    }
}
