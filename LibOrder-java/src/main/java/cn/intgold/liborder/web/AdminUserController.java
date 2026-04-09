package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.entity.AxUser;
import cn.intgold.liborder.mapper.AxUserMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
public class AdminUserController extends BaseWebController {

    private final AxUserMapper userMapper;

    @GetMapping("/list")
    public CloudResult list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        requireAdmin(req);
        LambdaQueryWrapper<AxUser> q = new LambdaQueryWrapper<>();
        if (search != null && !search.isBlank()) {
            q.and(w -> w.like(AxUser::getUserName, search)
                    .or().like(AxUser::getUserMobile, search));
        }
        q.orderByDesc(AxUser::getUserAddTime);
        Page<AxUser> pg = userMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxUser u : pg.getRecords()) {
            list.add(toRow(u));
        }
        return CloudResult.ok(Map.of("list", list, "total", pg.getTotal()));
    }

    @GetMapping("/{id}")
    public CloudResult detail(@PathVariable String id, HttpServletRequest req) {
        requireAdmin(req);
        AxUser u = userMapper.selectById(id);
        if (u == null) return CloudResult.ok(null);
        return CloudResult.ok(toRow(u));
    }

    private Map<String, Object> toRow(AxUser u) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", u.getId());
        row.put("name", u.getUserName() != null ? u.getUserName() : "未填写");
        row.put("mobile", u.getUserMobile() != null ? u.getUserMobile() : "");
        row.put("registerTime", TimeUtil.timestamp2Time(u.getUserAddTime(), "Y-M-D h:m"));
        return row;
    }
}
