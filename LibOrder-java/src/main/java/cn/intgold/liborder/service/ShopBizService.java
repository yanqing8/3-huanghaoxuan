package cn.intgold.liborder.service;

import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxShop;
import cn.intgold.liborder.entity.AxStudyRoom;
import cn.intgold.liborder.mapper.AxShopMapper;
import cn.intgold.liborder.mapper.AxStudyRoomMapper;
import cn.intgold.liborder.util.JsonUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ShopBizService {

    private final AxShopMapper shopMapper;
    private final AxStudyRoomMapper roomMapper;

    private String pid() {
        return RequestContext.pid();
    }

    public Map<String, Object> getShopList(Map<String, Object> input) {
        Double lat = input.get("latitude") == null ? null : ((Number) input.get("latitude")).doubleValue();
        Double lng = input.get("longitude") == null ? null : ((Number) input.get("longitude")).doubleValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search")).trim();

        List<AxShop> shops = shopMapper.selectList(new LambdaQueryWrapper<AxShop>()
                .eq(AxShop::getPid, pid())
                .eq(AxShop::getShopStatus, 1)
                .like(search != null && !search.isEmpty(), AxShop::getShopName, search)
                .orderByAsc(AxShop::getShopOrder)
                .orderByDesc(AxShop::getShopAddTime));

        List<Map<String, Object>> list = new ArrayList<>();
        for (AxShop s : shops) {
            Map<String, Object> m = shopToMap(s);
            if (lat != null && lng != null && s.getShopLatitude() != null && s.getShopLongitude() != null) {
                double dist = haversine(lat, lng, s.getShopLatitude().doubleValue(), s.getShopLongitude().doubleValue());
                m.put("distance", Math.round(dist));
            }
            list.add(m);
        }

        if (lat != null && lng != null) {
            list.sort(Comparator.comparingLong(a -> (long) a.getOrDefault("distance", Long.MAX_VALUE)));
        }

        return Map.of("list", list);
    }

    public Map<String, Object> viewShop(String shopId) {
        AxShop shop = shopMapper.selectOne(new LambdaQueryWrapper<AxShop>()
                .eq(AxShop::getPid, pid())
                .eq(AxShop::getId, shopId)
                .eq(AxShop::getShopStatus, 1));
        if (shop == null) {
            return null;
        }
        Map<String, Object> m = shopToMap(shop);

        List<AxStudyRoom> rooms = roomMapper.selectList(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getShopId, shopId)
                .eq(AxStudyRoom::getRoomStatus, StudyBizService.ROOM_STATUS_COMM)
                .orderByAsc(AxStudyRoom::getRoomOrder)
                .orderByDesc(AxStudyRoom::getRoomAddTime));
        List<Map<String, Object>> roomList = new ArrayList<>();
        for (AxStudyRoom r : rooms) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("id", r.getId());
            rm.put("title", r.getRoomTitle());
            String desc = r.getRoomDesc() != null ? r.getRoomDesc() : "";
            Map<String, Object> style = JsonUtil.parseMap(r.getRoomStyle());
            rm.put("hint", desc);
            rm.put("pic", style != null ? style.get("pic") : null);
            roomList.add(rm);
        }
        m.put("rooms", roomList);
        return m;
    }

    private Map<String, Object> shopToMap(AxShop s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getShopName());
        m.put("address", s.getShopAddress());
        m.put("phone", s.getShopPhone());
        m.put("cover", s.getShopCover());
        m.put("latitude", s.getShopLatitude());
        m.put("longitude", s.getShopLongitude());
        m.put("open", s.getShopOpen() != null && s.getShopOpen() == 1);
        m.put("desc", s.getShopDesc());
        m.put("tags", JsonUtil.parseList(s.getShopTags()));
        m.put("rating", s.getShopRating());
        return m;
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
