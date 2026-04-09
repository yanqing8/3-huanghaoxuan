package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/merchant/booking")
@RequiredArgsConstructor
public class MerchantBookingController extends BaseWebController {

    private final AxShopMapper shopMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final AxStudyRoomMapper roomMapper;
    private final AxUserMapper userMapper;
    private final AxMerchantMapper merchantMapper;

    private AxShop myShop(String merchantId) {
        AxShop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, merchantId).last("LIMIT 1"));
        if (shop == null) throw new BizException("请先完善店铺信息");
        return shop;
    }

    @GetMapping("/list")
    public CloudResult list(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String room,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);

        List<String> roomIds = roomMapper.selectList(
                        new LambdaQueryWrapper<AxStudyRoom>().eq(AxStudyRoom::getShopId, shop.getId())
                                .select(AxStudyRoom::getId))
                .stream().map(AxStudyRoom::getId).toList();
        if (roomIds.isEmpty()) return CloudResult.ok(Map.of("list", List.of(), "total", 0));

        LambdaQueryWrapper<AxStudyBooking> q = new LambdaQueryWrapper<>();
        q.in(AxStudyBooking::getBookRoomId, roomIds);
        if (date != null && !date.isBlank()) q.eq(AxStudyBooking::getBookDay, date);
        if (room != null && !room.isBlank()) q.eq(AxStudyBooking::getBookRoomTitle, room);
        if (status != null) q.eq(AxStudyBooking::getBookStatus, status);
        if (search != null && !search.isBlank()) {
            q.and(w -> w.like(AxStudyBooking::getBookCode, search));
        }
        q.orderByDesc(AxStudyBooking::getBookAddTime);

        Page<AxStudyBooking> pg = bookingMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxStudyBooking b : pg.getRecords()) {
            list.add(toRow(b));
        }

        List<String> roomNames = roomMapper.selectList(
                        new LambdaQueryWrapper<AxStudyRoom>().eq(AxStudyRoom::getShopId, shop.getId())
                                .select(AxStudyRoom::getRoomTitle))
                .stream().map(AxStudyRoom::getRoomTitle).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("total", pg.getTotal());
        result.put("roomOptions", roomNames);
        return CloudResult.ok(result);
    }

    @PostMapping("/{id}/verify")
    public CloudResult verify(@PathVariable String id,
                              @RequestBody Map<String, Object> body,
                              HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);

        AxStudyBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException("预约不存在");
        ensureOwner(b, shop);
        if (b.getBookStatus() != 1) throw new BizException("该预约状态不允许核销");

        b.setBookStatus(2);
        b.setBookVerifyTime(TimeUtil.nowMs());
        AxMerchant m = merchantMapper.selectById(merchantId);
        b.setBookVerifyBy(m != null ? m.getMerchantName() : merchantId);

        String method = str(body, "method");
        if (!method.isBlank()) {
            b.setBookPayMethod(method);
            Object amt = body.get("amount");
            if (amt != null) {
                b.setBookPayAmount(new BigDecimal(String.valueOf(amt)));
            }
            b.setBookPayRemark(str(body, "remark"));
        }
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.updateById(b);

        audit(req, m != null ? m.getMerchantAccount() : merchantId, "merchant", "预约管理",
                "核销预约 " + b.getBookCode() + (method.isBlank() ? "" : "，支付方式：" + method));
        return CloudResult.ok();
    }

    @PostMapping("/{id}/cancel")
    public CloudResult cancel(@PathVariable String id,
                              @RequestBody(required = false) Map<String, String> body,
                              HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);

        AxStudyBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException("预约不存在");
        ensureOwner(b, shop);
        if (b.getBookStatus() != 1) throw new BizException("该预约不可取消");

        b.setBookStatus(10);
        b.setBookCancelReason(body != null ? body.getOrDefault("reason", "商家取消") : "商家取消");
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.updateById(b);
        return CloudResult.ok();
    }

    private void ensureOwner(AxStudyBooking b, AxShop shop) {
        AxStudyRoom room = roomMapper.selectById(b.getBookRoomId());
        if (room == null || !shop.getId().equals(room.getShopId())) {
            throw new BizException("无权操作该预约");
        }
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

        String payStatus = "";
        if (b.getBookStatus() == 2) {
            payStatus = b.getBookPayMethod() != null && !b.getBookPayMethod().isBlank() ? "已付" : "";
        }
        row.put("payStatus", payStatus);

        AxUser u = findUserByBookUserId(b.getBookUserId());
        row.put("user", u != null && u.getUserName() != null && !u.getUserName().isBlank() ? u.getUserName() : "匿名用户");
        row.put("phone", u != null && u.getUserMobile() != null ? u.getUserMobile() : "");
        return row;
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

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }
}
