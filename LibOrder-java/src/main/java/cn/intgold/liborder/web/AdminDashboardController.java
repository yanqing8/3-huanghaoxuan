package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardController extends BaseWebController {

    private final AxMerchantMapper merchantMapper;
    private final AxShopMapper shopMapper;
    private final AxUserMapper userMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final AxAuditLogMapper logMapper;

    @GetMapping("/dashboard")
    public CloudResult dashboard(HttpServletRequest req) {
        requireAdmin(req);
        String today = TimeUtil.timeYmd();
        long merchantCount = merchantMapper.selectCount(null);
        long shopCount = shopMapper.selectCount(null);
        long userCount = userMapper.selectCount(null);
        long todayBookings = bookingMapper.selectCount(
                new LambdaQueryWrapper<AxStudyBooking>().eq(AxStudyBooking::getBookDay, today));

        List<AxMerchant> recentMerchants = merchantMapper.selectList(
                new LambdaQueryWrapper<AxMerchant>().orderByDesc(AxMerchant::getMerchantAddTime).last("LIMIT 5"));
        List<Map<String, Object>> mList = new ArrayList<>();
        for (AxMerchant m : recentMerchants) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", m.getMerchantName());
            r.put("account", m.getMerchantAccount());
            r.put("status", m.getMerchantStatus() == 1 ? "正常" : "冻结");
            r.put("createdAt", TimeUtil.timestamp2Time(m.getMerchantAddTime(), "Y-M-D"));
            mList.add(r);
        }

        List<AxStudyBooking> recentBookings = bookingMapper.selectList(
                new LambdaQueryWrapper<AxStudyBooking>().orderByDesc(AxStudyBooking::getBookAddTime).last("LIMIT 5"));
        List<Map<String, Object>> bList = new ArrayList<>();
        for (AxStudyBooking b : recentBookings) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("user", maskedUserName(findUserByBookUserId(b.getBookUserId())));
            r.put("room", b.getBookRoomTitle());
            r.put("day", b.getBookDay());
            r.put("statusCode", b.getBookStatus());
            r.put("status", statusText(b.getBookStatus()));
            bList.add(r);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("merchantCount", merchantCount);
        data.put("shopCount", shopCount);
        data.put("userCount", userCount);
        data.put("todayBookings", todayBookings);
        data.put("recentMerchants", mList);
        data.put("recentBookings", bList);
        return CloudResult.ok(data);
    }

    @GetMapping("/logs")
    public CloudResult logs(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String operatorType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        requireAdmin(req);
        LambdaQueryWrapper<AxAuditLog> q = new LambdaQueryWrapper<>();
        if (operatorType != null && !operatorType.isBlank()) {
            q.eq(AxAuditLog::getLogRole, operatorType);
        }
        if (search != null && !search.isBlank()) {
            q.and(w -> w.like(AxAuditLog::getLogOperator, search)
                    .or().like(AxAuditLog::getLogAction, search));
        }
        if (startDate != null && !startDate.isBlank()) {
            q.ge(AxAuditLog::getLogTime, TimeUtil.time2Timestamp(startDate));
        }
        if (endDate != null && !endDate.isBlank()) {
            q.le(AxAuditLog::getLogTime, TimeUtil.time2Timestamp(endDate) + 86400_000L);
        }
        q.orderByDesc(AxAuditLog::getLogTime);

        var pg = logMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxAuditLog l : pg.getRecords()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("time", TimeUtil.timestamp2Time(l.getLogTime(), "Y-M-D h:m:s"));
            r.put("operator", l.getLogOperator());
            r.put("role", "admin".equals(l.getLogRole()) ? "管理员" : "商家");
            r.put("module", l.getLogModule());
            r.put("action", l.getLogAction());
            r.put("ip", l.getLogIp());
            r.put("result", l.getLogResult());
            list.add(r);
        }
        return CloudResult.ok(Map.of("list", list, "total", pg.getTotal()));
    }

    private String statusText(int s) {
        return switch (s) {
            case 1 -> "待到店";
            case 2 -> "已核销";
            case 10 -> "已取消";
            case 99 -> "平台取消";
            default -> "未知";
        };
    }
}
