package cn.intgold.liborder.service;

import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitService implements ApplicationRunner {

    private final AxSetupMapper setupMapper;
    private final AxAdminMapper adminMapper;
    private final AxNewsMapper newsMapper;
    private final AxMeetMapper meetMapper;
    private final AxMerchantMapper merchantMapper;
    private final AppProperties appProperties;
    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        ensureColumns();
        String pid = appProperties.getDefaultPid();
        initSetup(pid);
        initAdmin(pid);
        initDemoMerchant();
        seedDemoIfEmpty(pid);
    }

    /** 安全地补齐可能缺少的数据库列 */
    private void ensureColumns() {
        String[] alters = {
            "ALTER TABLE ax_setup ADD COLUMN setup_config TEXT",
            "ALTER TABLE ax_merchant ADD COLUMN must_change_pwd INT DEFAULT 0",
        };
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String sql : alters) {
                try {
                    stmt.execute(sql);
                    log.info("[DataInit] Executed: {}", sql);
                } catch (Exception ignore) {
                    // column already exists, safe to ignore
                }
            }
        } catch (Exception e) {
            log.warn("[DataInit] ensureColumns failed: {}", e.getMessage());
        }
    }

    private void initSetup(String pid) {
        long c = setupMapper.selectCount(new LambdaQueryWrapper<AxSetup>().eq(AxSetup::getPid, pid));
        if (c > 0) {
            return;
        }
        String id = TimeUtil.makeId();
        AxSetup s = new AxSetup();
        s.setId(id);
        s.setPid(pid);
        s.setSetupId(id);
        s.setSetupAbout("关于我们");
        s.setSetupAddTime(TimeUtil.nowMs());
        s.setSetupEditTime(TimeUtil.nowMs());
        setupMapper.insert(s);
        log.info("Initialized ax_setup for pid={}", pid);
    }

    private void initAdmin(String pid) {
        long c = adminMapper.selectCount(new LambdaQueryWrapper<AxAdmin>().eq(AxAdmin::getPid, pid));
        if (c > 0) {
            return;
        }
        String id = TimeUtil.makeId();
        AxAdmin a = new AxAdmin();
        a.setId(id);
        a.setPid(pid);
        a.setAdminId(id);
        a.setAdminName("系统管理员");
        a.setAdminPhone("13900000000");
        a.setAdminType(1);
        a.setAdminStatus(1);
        a.setAdminAddTime(TimeUtil.nowMs());
        a.setAdminEditTime(TimeUtil.nowMs());
        adminMapper.insert(a);
        log.info("Initialized ax_admin for pid={}", pid);
    }

    private void initDemoMerchant() {
        long c = merchantMapper.selectCount(
                new LambdaQueryWrapper<AxMerchant>().eq(AxMerchant::getMerchantAccount, "xuehai"));
        if (c > 0) return;
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        AxMerchant m = new AxMerchant();
        m.setId("M20260409001");
        m.setMerchantName("学海书院");
        m.setMerchantAccount("xuehai");
        m.setMerchantPassword(enc.encode("123456"));
        m.setMerchantContact("张三");
        m.setMerchantPhone("13800001111");
        m.setMerchantRemark("测试商家");
        m.setMerchantStatus(1);
        m.setMustChangePwd(0);
        m.setMerchantAddTime(TimeUtil.nowMs());
        m.setMerchantEditTime(TimeUtil.nowMs());
        merchantMapper.insert(m);
        log.info("Initialized demo merchant: xuehai / 123456");
    }

    private void seedDemoIfEmpty(String pid) {
        if (newsMapper.selectCount(new LambdaQueryWrapper<AxNews>().eq(AxNews::getPid, pid)) > 0) {
            return;
        }
        String[][] cats = {{"1", "本馆动态"}, {"4", "服务指南"}};
        for (String[] cat : cats) {
            AxNews n = new AxNews();
            String nid = TimeUtil.makeId();
            n.setId(nid);
            n.setPid(pid);
            n.setNewsId(nid);
            n.setNewsAdminId("1");
            n.setNewsTitle(cat[1] + "标题1");
            n.setNewsDesc(cat[1] + "简介1");
            n.setNewsCateId(cat[0]);
            n.setNewsCateName(cat[1]);
            n.setNewsContent(JsonUtil.toJson(List.of(Map.of("type", "text", "val", cat[1] + "内容1"))));
            n.setNewsPic(JsonUtil.toJson(List.of("/images/default_cover_pic.gif")));
            n.setNewsStatus(1);
            n.setNewsAddTime(TimeUtil.nowMs());
            n.setNewsEditTime(TimeUtil.nowMs());
            newsMapper.insert(n);
        }

        String[][] meets = {{"1", "进馆预约"}, {"2", "活动讲座"}};
        for (String[] m : meets) {
            AxMeet meet = new AxMeet();
            String mid = TimeUtil.makeId();
            meet.setId(mid);
            meet.setPid(pid);
            meet.setMeetId(mid);
            meet.setMeetAdminId("1");
            meet.setMeetTitle(m[1] + "标题1");
            meet.setMeetTypeId(m[0]);
            meet.setMeetTypeName(m[1]);
            meet.setMeetStatus(1);
            meet.setMeetOrder(9999);
            meet.setMeetIsShowLimit(1);
            meet.setMeetContent(JsonUtil.toJson(List.of(Map.of("type", "text", "val", m[1] + "内容1"))));
            meet.setMeetDays(JsonUtil.toJson(List.of()));
            meet.setMeetStyleSet(JsonUtil.toJson(Map.of("desc", m[1] + "简介1", "pic", "/images/default_cover_pic.gif")));
            List<Map<String, Object>> form = new ArrayList<>();
            form.add(lineField("姓名", "请填写您的姓名", true));
            form.add(lineField("手机", "请填写您的手机号码", true));
            meet.setMeetFormSet(JsonUtil.toJson(form));
            meet.setMeetAddTime(TimeUtil.nowMs());
            meet.setMeetEditTime(TimeUtil.nowMs());
            meetMapper.insert(meet);
        }
        log.info("Seeded demo news & meet for pid={}", pid);
    }

    private Map<String, Object> lineField(String title, String desc, boolean must) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("type", "line");
        x.put("title", title);
        x.put("desc", desc);
        x.put("must", must);
        x.put("len", 50);
        Map<String, Object> only = new LinkedHashMap<>();
        only.put("mode", "all");
        only.put("cnt", -1);
        x.put("onlySet", only);
        x.put("selectOptions", List.of("", ""));
        x.put("mobileTruth", true);
        x.put("checkBoxLimit", 2);
        return x;
    }
}
