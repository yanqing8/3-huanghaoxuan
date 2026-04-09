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
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
public class MerchantDashboardController extends BaseWebController {

    private final AxShopMapper shopMapper;
    private final AxStudyRoomMapper roomMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final AxUserMapper userMapper;

    @GetMapping("/dashboard")
    public CloudResult dashboard(HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, merchantId).last("LIMIT 1"));
        if (shop == null) {
            return CloudResult.ok(Map.of(
                    "todayBookings", 0, "pendingVerify", 0, "verified", 0, "roomCount", 0,
                    "pendingList", List.of()));
        }

        String today = TimeUtil.timeYmd();
        List<String> roomIds = roomMapper.selectList(
                        new LambdaQueryWrapper<AxStudyRoom>().eq(AxStudyRoom::getShopId, shop.getId())
                                .select(AxStudyRoom::getId))
                .stream().map(AxStudyRoom::getId).toList();

        long roomCount = roomIds.size();
        long todayBookings = 0, pendingVerify = 0, verified = 0;
        List<Map<String, Object>> pendingList = new ArrayList<>();

        if (!roomIds.isEmpty()) {
            todayBookings = bookingMapper.selectCount(
                    new LambdaQueryWrapper<AxStudyBooking>()
                            .in(AxStudyBooking::getBookRoomId, roomIds)
                            .eq(AxStudyBooking::getBookDay, today));
            pendingVerify = bookingMapper.selectCount(
                    new LambdaQueryWrapper<AxStudyBooking>()
                            .in(AxStudyBooking::getBookRoomId, roomIds)
                            .eq(AxStudyBooking::getBookDay, today)
                            .eq(AxStudyBooking::getBookStatus, 1));
            verified = bookingMapper.selectCount(
                    new LambdaQueryWrapper<AxStudyBooking>()
                            .in(AxStudyBooking::getBookRoomId, roomIds)
                            .eq(AxStudyBooking::getBookDay, today)
                            .eq(AxStudyBooking::getBookStatus, 2));

            List<AxStudyBooking> pending = bookingMapper.selectList(
                    new LambdaQueryWrapper<AxStudyBooking>()
                            .in(AxStudyBooking::getBookRoomId, roomIds)
                            .eq(AxStudyBooking::getBookDay, today)
                            .eq(AxStudyBooking::getBookStatus, 1)
                            .orderByAsc(AxStudyBooking::getBookTimeStart)
                            .last("LIMIT 10"));
            for (AxStudyBooking b : pending) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", b.getId());
                row.put("code", b.getBookCode());
                row.put("user", maskedUserName(findUserByBookUserId(b.getBookUserId())));
                row.put("room", b.getBookRoomTitle());
                row.put("seat", b.getBookSeatLabel());
                row.put("time", b.getBookTimeStart() + "-" + b.getBookTimeEnd());
                pendingList.add(row);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todayBookings", todayBookings);
        data.put("pendingVerify", pendingVerify);
        data.put("verified", verified);
        data.put("roomCount", roomCount);
        data.put("pendingList", pendingList);
        return CloudResult.ok(data);
    }
}
