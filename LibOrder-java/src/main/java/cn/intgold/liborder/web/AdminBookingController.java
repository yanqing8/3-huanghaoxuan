package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.entity.AxStudyBooking;
import cn.intgold.liborder.entity.AxUser;
import cn.intgold.liborder.mapper.AxStudyBookingMapper;
import cn.intgold.liborder.mapper.AxUserMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/booking")
@RequiredArgsConstructor
public class AdminBookingController extends BaseWebController {

    private final AxStudyBookingMapper bookingMapper;
    private final AxUserMapper userMapper;

    @GetMapping("/list")
    public CloudResult list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        requireAdmin(req);
        LambdaQueryWrapper<AxStudyBooking> q = new LambdaQueryWrapper<>();
        if (status != null) q.eq(AxStudyBooking::getBookStatus, status);
        if (startDate != null && !startDate.isBlank()) q.ge(AxStudyBooking::getBookDay, startDate);
        if (endDate != null && !endDate.isBlank()) q.le(AxStudyBooking::getBookDay, endDate);
        if (search != null && !search.isBlank()) {
            q.and(w -> w.like(AxStudyBooking::getBookCode, search)
                    .or().like(AxStudyBooking::getBookRoomTitle, search));
        }
        q.orderByDesc(AxStudyBooking::getBookAddTime);

        Page<AxStudyBooking> pg = bookingMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxStudyBooking b : pg.getRecords()) {
            list.add(toRow(b));
        }
        return CloudResult.ok(Map.of("list", list, "total", pg.getTotal()));
    }

    @PostMapping("/{id}/cancel")
    public CloudResult cancel(@PathVariable String id,
                              @RequestBody Map<String, String> body,
                              HttpServletRequest req) {
        requireAdmin(req);
        AxStudyBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException("预约不存在");
        if (b.getBookStatus() != 1) throw new BizException("该预约不可取消");
        b.setBookStatus(99);
        b.setBookCancelReason(body.getOrDefault("reason", "管理员取消"));
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.updateById(b);
        audit(req, "admin", "admin", "预约监管",
                "强制取消预约 " + b.getBookCode() + "，原因：" + b.getBookCancelReason());
        return CloudResult.ok();
    }

    private Map<String, Object> toRow(AxStudyBooking b) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", b.getId());
        row.put("code", b.getBookCode());
        row.put("room", b.getBookRoomTitle());
        row.put("seat", b.getBookSeatLabel());
        row.put("day", b.getBookDay());
        row.put("time", b.getBookTimeStart() + "-" + b.getBookTimeEnd());
        row.put("statusCode", b.getBookStatus());
        row.put("status", statusText(b.getBookStatus()));

        row.put("user", maskedUserName(findUserByBookUserId(b.getBookUserId())));
        row.put("createdAt", TimeUtil.timestamp2Time(b.getBookAddTime(), "Y-M-D h:m"));
        if (b.getBookVerifyTime() != null) {
            row.put("verifyTime", TimeUtil.timestamp2Time(b.getBookVerifyTime(), "Y-M-D h:m"));
        }
        row.put("payMethod", b.getBookPayMethod());
        row.put("payAmount", b.getBookPayAmount());
        row.put("payRemark", b.getBookPayRemark());
        row.put("cancelReason", b.getBookCancelReason());
        return row;
    }

    private String statusText(int s) {
        return switch (s) {
            case 1 -> "待到店";
            case 2 -> "已核销";
            case 10 -> "已取消";
            case 20 -> "已过期";
            case 99 -> "平台取消";
            default -> "未知";
        };
    }
}
