package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/merchant/room")
@RequiredArgsConstructor
public class MerchantRoomController extends BaseWebController {

    private final AxShopMapper shopMapper;
    private final AxStudyRoomMapper roomMapper;
    private final AxStudySeatMapper seatMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final AxMerchantMapper merchantMapper;
    private final AppProperties appProperties;

    private AxShop myShop(String merchantId) {
        AxShop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, merchantId).last("LIMIT 1"));
        if (shop == null) throw new BizException("请先完善店铺信息");
        return shop;
    }

    @GetMapping("/list")
    public CloudResult list(HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        String today = TimeUtil.timeYmd();
        List<AxStudyRoom> rooms = roomMapper.selectList(
                new LambdaQueryWrapper<AxStudyRoom>()
                        .eq(AxStudyRoom::getShopId, shop.getId())
                        .orderByAsc(AxStudyRoom::getRoomOrder));

        List<Map<String, Object>> list = new ArrayList<>();
        for (AxStudyRoom r : rooms) {
            long seatCount = seatMapper.selectCount(
                    new LambdaQueryWrapper<AxStudySeat>().eq(AxStudySeat::getSeatRoomId, r.getId()));
            long todayBooks = bookingMapper.selectCount(
                    new LambdaQueryWrapper<AxStudyBooking>()
                            .eq(AxStudyBooking::getBookRoomId, r.getId())
                            .eq(AxStudyBooking::getBookDay, today)
                            .eq(AxStudyBooking::getBookStatus, 1));

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", r.getId());
            row.put("title", r.getRoomTitle());
            row.put("seatCount", seatCount);
            row.put("todayBooks", todayBooks);
            row.put("status", r.getRoomStatus());
            list.add(row);
        }
        return CloudResult.ok(Map.of("list", list));
    }

    @GetMapping("/{id}")
    public CloudResult detail(@PathVariable String id, HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(id);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");
        return CloudResult.ok(roomToMap(room));
    }

    @PostMapping("/create")
    public CloudResult create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        String title = str(body, "title");
        if (title.isBlank()) throw new BizException("请输入自习室名称");

        AxStudyRoom room = new AxStudyRoom();
        room.setId(TimeUtil.makeId());
        room.setPid(appProperties.getDefaultPid());
        room.setShopId(shop.getId());
        room.setRoomAdminId(merchantId);
        room.setRoomTitle(title);
        room.setRoomDesc(str(body, "rules"));
        room.setRoomContent(JsonUtil.toJson(List.of()));
        fillRoom(room, body);
        room.setRoomStatus(1);
        room.setRoomOrder(9999);
        room.setRoomAddTime(TimeUtil.nowMs());
        room.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.insert(room);

        AxMerchant m = merchantMapper.selectById(merchantId);
        audit(req, m != null ? m.getMerchantAccount() : merchantId, "merchant", "自习室", "新建自习室「" + title + "」");
        return CloudResult.ok(Map.of("id", room.getId()));
    }

    @PostMapping("/{id}/update")
    public CloudResult update(@PathVariable String id,
                              @RequestBody Map<String, Object> body,
                              HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(id);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");

        room.setRoomTitle(str(body, "title"));
        room.setRoomDesc(str(body, "rules"));
        fillRoom(room, body);
        room.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.updateById(room);
        return CloudResult.ok();
    }

    @PostMapping("/{id}/toggle")
    public CloudResult toggle(@PathVariable String id, HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(id);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");
        room.setRoomStatus(room.getRoomStatus() == 1 ? 0 : 1);
        room.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.updateById(room);
        return CloudResult.ok();
    }

    // ─── 座位管理 ───

    @GetMapping("/{roomId}/seats")
    public CloudResult seats(@PathVariable String roomId, HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(roomId);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");

        List<AxStudySeat> seats = seatMapper.selectList(
                new LambdaQueryWrapper<AxStudySeat>()
                        .eq(AxStudySeat::getSeatRoomId, roomId)
                        .orderByAsc(AxStudySeat::getSeatSort));
        List<Map<String, Object>> list = new ArrayList<>();
        for (AxStudySeat s : seats) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", s.getId());
            row.put("label", s.getSeatLabel());
            row.put("enabled", s.getSeatEnabled() == 1);
            list.add(row);
        }
        return CloudResult.ok(Map.of("list", list, "roomTitle", room.getRoomTitle()));
    }

    @PostMapping("/{roomId}/seats/batch")
    public CloudResult batchSeats(@PathVariable String roomId,
                                  @RequestBody Map<String, Object> body,
                                  HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(roomId);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");

        String prefix = str(body, "prefix");
        int startNum = numInt(body, "startNum", 1);
        int count = numInt(body, "count", 10);
        if (count > 200) count = 200;

        for (int i = 0; i < count; i++) {
            int num = startNum + i;
            String label = prefix + String.format("%02d", num);
            AxStudySeat seat = new AxStudySeat();
            seat.setId(TimeUtil.makeId());
            seat.setPid(appProperties.getDefaultPid());
            seat.setSeatRoomId(roomId);
            seat.setSeatLabel(label);
            seat.setSeatSort(i);
            seat.setSeatEnabled(1);
            seat.setSeatAddTime(TimeUtil.nowMs());
            seat.setSeatEditTime(TimeUtil.nowMs());
            seatMapper.insert(seat);
        }
        return CloudResult.ok(Map.of("count", count));
    }

    @PostMapping("/{roomId}/seats/{seatId}/toggle")
    public CloudResult toggleSeat(@PathVariable String roomId, @PathVariable String seatId,
                                  HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = myShop(merchantId);
        AxStudyRoom room = roomMapper.selectById(roomId);
        if (room == null || !shop.getId().equals(room.getShopId())) throw new BizException("自习室不存在");

        AxStudySeat seat = seatMapper.selectById(seatId);
        if (seat == null || !roomId.equals(seat.getSeatRoomId())) throw new BizException("座位不存在");
        seat.setSeatEnabled(seat.getSeatEnabled() == 1 ? 0 : 1);
        seat.setSeatEditTime(TimeUtil.nowMs());
        seatMapper.updateById(seat);
        return CloudResult.ok();
    }

    // ─── helpers ───

    private void fillRoom(AxStudyRoom room, Map<String, Object> body) {
        Object tsObj = body.get("timeSlots");
        if (tsObj instanceof List<?> tsList) {
            Map<String, Object> style = new LinkedHashMap<>();
            style.put("desc", str(body, "rules"));
            style.put("coverUrl", str(body, "coverUrl"));
            style.put("priceNote", str(body, "priceNote"));
            style.put("timeSlots", tsList);
            room.setRoomStyle(JsonUtil.toJson(style));
        }
    }

    private Map<String, Object> roomToMap(AxStudyRoom room) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", room.getId());
        m.put("title", room.getRoomTitle());
        m.put("rules", room.getRoomDesc() != null ? room.getRoomDesc() : "");
        m.put("status", room.getRoomStatus());
        Map<String, Object> style = JsonUtil.parseMap(room.getRoomStyle());
        if (style != null) {
            m.put("coverUrl", style.getOrDefault("coverUrl", ""));
            m.put("priceNote", style.getOrDefault("priceNote", ""));
            m.put("timeSlots", style.getOrDefault("timeSlots", List.of()));
        } else {
            m.put("coverUrl", "");
            m.put("priceNote", "");
            m.put("timeSlots", List.of());
        }
        return m;
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    private static int numInt(Map<String, Object> m, String key, int def) {
        Object v = m.get(key);
        if (v == null) return def;
        return Integer.parseInt(String.valueOf(v));
    }
}
