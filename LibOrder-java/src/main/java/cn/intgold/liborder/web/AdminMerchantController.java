package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.entity.AxMerchant;
import cn.intgold.liborder.entity.AxShop;
import cn.intgold.liborder.mapper.AxMerchantMapper;
import cn.intgold.liborder.mapper.AxShopMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/merchant")
@RequiredArgsConstructor
public class AdminMerchantController extends BaseWebController {

    private final AxMerchantMapper merchantMapper;
    private final AxShopMapper shopMapper;
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @GetMapping("/list")
    public CloudResult list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        requireAdmin(req);
        LambdaQueryWrapper<AxMerchant> q = new LambdaQueryWrapper<>();
        if (search != null && !search.isBlank()) {
            q.and(w -> w.like(AxMerchant::getMerchantName, search)
                    .or().like(AxMerchant::getMerchantAccount, search));
        }
        if ("normal".equals(status)) q.eq(AxMerchant::getMerchantStatus, 1);
        if ("frozen".equals(status)) q.eq(AxMerchant::getMerchantStatus, 0);
        q.orderByDesc(AxMerchant::getMerchantAddTime);

        Page<AxMerchant> pg = merchantMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxMerchant m : pg.getRecords()) {
            long shopCount = shopMapper.selectCount(
                    new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, m.getId()));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("name", m.getMerchantName());
            row.put("account", m.getMerchantAccount());
            row.put("contact", m.getMerchantContact());
            row.put("phone", m.getMerchantPhone());
            row.put("shopCount", shopCount);
            row.put("status", m.getMerchantStatus() == 1 ? "正常" : "冻结");
            row.put("createdAt", TimeUtil.timestamp2Time(m.getMerchantAddTime(), "Y-M-D"));
            list.add(row);
        }
        return CloudResult.ok(Map.of("list", list, "total", pg.getTotal()));
    }

    @PostMapping("/create")
    public CloudResult create(@RequestBody Map<String, String> body, HttpServletRequest req) {
        requireAdmin(req);
        String account = body.get("account");
        String name = body.get("name");
        String password = body.get("password");
        if (account == null || name == null || password == null)
            throw new BizException("参数不完整");
        if (password.length() < 6) throw new BizException("密码至少6位");

        long exists = merchantMapper.selectCount(
                new LambdaQueryWrapper<AxMerchant>().eq(AxMerchant::getMerchantAccount, account));
        if (exists > 0) throw new BizException("账号已存在");

        AxMerchant m = new AxMerchant();
        m.setId(TimeUtil.makeId());
        m.setMerchantName(name);
        m.setMerchantAccount(account);
        m.setMerchantPassword(ENCODER.encode(password));
        m.setMerchantContact(body.getOrDefault("contact", ""));
        m.setMerchantPhone(body.getOrDefault("phone", ""));
        m.setMerchantRemark(body.getOrDefault("remark", ""));
        m.setMerchantStatus(1);
        m.setMustChangePwd(1);
        m.setMerchantAddTime(TimeUtil.nowMs());
        m.setMerchantEditTime(TimeUtil.nowMs());
        merchantMapper.insert(m);

        audit(req, "admin", "admin", "商家管理", "创建商家「" + name + "」");
        return CloudResult.ok(Map.of("id", m.getId()));
    }

    @PostMapping("/{id}/freeze")
    public CloudResult freeze(@PathVariable String id, HttpServletRequest req) {
        requireAdmin(req);
        AxMerchant m = merchantMapper.selectById(id);
        if (m == null) throw new BizException("商家不存在");
        m.setMerchantStatus(0);
        m.setMerchantEditTime(TimeUtil.nowMs());
        merchantMapper.updateById(m);
        audit(req, "admin", "admin", "商家管理", "冻结商家「" + m.getMerchantName() + "」");
        return CloudResult.ok();
    }

    @PostMapping("/{id}/unfreeze")
    public CloudResult unfreeze(@PathVariable String id, HttpServletRequest req) {
        requireAdmin(req);
        AxMerchant m = merchantMapper.selectById(id);
        if (m == null) throw new BizException("商家不存在");
        m.setMerchantStatus(1);
        m.setMerchantEditTime(TimeUtil.nowMs());
        merchantMapper.updateById(m);
        audit(req, "admin", "admin", "商家管理", "解冻商家「" + m.getMerchantName() + "」");
        return CloudResult.ok();
    }

    @PostMapping("/{id}/reset-password")
    public CloudResult resetPassword(@PathVariable String id,
                                     @RequestBody Map<String, String> body,
                                     HttpServletRequest req) {
        requireAdmin(req);
        AxMerchant m = merchantMapper.selectById(id);
        if (m == null) throw new BizException("商家不存在");
        String newPwd = body.get("newPassword");
        if (newPwd == null || newPwd.length() < 6) throw new BizException("密码至少6位");
        m.setMerchantPassword(ENCODER.encode(newPwd));
        m.setMustChangePwd(1);
        m.setMerchantEditTime(TimeUtil.nowMs());
        merchantMapper.updateById(m);
        audit(req, "admin", "admin", "商家管理", "重置商家「" + m.getMerchantName() + "」密码");
        return CloudResult.ok();
    }
}
