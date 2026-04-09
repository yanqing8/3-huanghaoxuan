package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxAdmin;
import cn.intgold.liborder.entity.AxStudyBooking;
import cn.intgold.liborder.entity.AxStudyDay;
import cn.intgold.liborder.entity.AxStudyRoom;
import cn.intgold.liborder.entity.AxStudySeat;
import cn.intgold.liborder.mapper.AxStudyBookingMapper;
import cn.intgold.liborder.mapper.AxStudyDayMapper;
import cn.intgold.liborder.mapper.AxStudyRoomMapper;
import cn.intgold.liborder.mapper.AxStudySeatMapper;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyAdminService {

    private final AxStudyRoomMapper roomMapper;
    private final AxStudySeatMapper seatMapper;
    private final AxStudyDayMapper dayMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final CalendarCache calendarCache;
    private final StudyBizService studyBizService;

    private String pid() {
        return RequestContext.pid();
    }

    private static int studyLeaveDayCount(String roomDaysJson) {
        List<Object> days = JsonUtil.parseList(roomDaysJson);
        String now = TimeUtil.timeYmd();
        int c = 0;
        for (Object d : days) {
            String ds = String.valueOf(d);
            if (ds.compareTo(now) >= 0) {
                c++;
            }
        }
        return c;
    }

    private static String must(Map<String, Object> p, String k) {
        Object v = p == null ? null : p.get(k);
        if (v == null || String.valueOf(v).isBlank()) {
            throw new BizException("缺少参数: " + k, ErrorCodes.DATA);
        }
        return String.valueOf(v);
    }

    private static int optInt(Map<String, Object> p, String k, int d) {
        Object v = p == null ? null : p.get(k);
        if (v == null) {
            return d;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return Integer.parseInt(String.valueOf(v));
    }

    @SuppressWarnings("unchecked")
    private void saveSchedule(String roomId, List<Map<String, Object>> daysSet) {
        dayMapper.delete(new LambdaQueryWrapper<AxStudyDay>()
                .eq(AxStudyDay::getPid, pid())
                .eq(AxStudyDay::getStudyDayRoomId, roomId));
        if (daysSet == null) {
            return;
        }
        for (Map<String, Object> dayNode : daysSet) {
            String dayStr = String.valueOf(dayNode.get("day"));
            String dayDesc = dayNode.get("dayDesc") == null ? "" : String.valueOf(dayNode.get("dayDesc"));
            Object timesObj = dayNode.get("times");
            List<Map<String, Object>> times = new ArrayList<>();
            if (timesObj instanceof List<?> raw) {
                for (Object o : raw) {
                    if (o instanceof Map) {
                        times.add(new LinkedHashMap<>((Map<String, Object>) o));
                    }
                }
            }
            AxStudyDay d = new AxStudyDay();
            String did = TimeUtil.makeId();
            d.setId(did);
            d.setPid(pid());
            d.setStudyDayRoomId(roomId);
            d.setStudyDayStr(dayStr);
            d.setStudyDayDesc(dayDesc);
            d.setStudyTimesJson(JsonUtil.toJson(times));
            d.setStudyDayAddTime(TimeUtil.nowMs());
            d.setStudyDayEditTime(TimeUtil.nowMs());
            dayMapper.insert(d);
        }
    }

    private List<String> extractDayKeys(List<Map<String, Object>> daysSet) {
        if (daysSet == null) {
            return List.of();
        }
        List<String> keys = new ArrayList<>();
        for (Map<String, Object> n : daysSet) {
            keys.add(String.valueOf(n.get("day")));
        }
        Collections.sort(keys);
        return keys;
    }

    public Map<String, Object> getRoomList(Map<String, Object> input) {
        int page = optInt(input, "page", 1);
        int size = optInt(input, "size", 20);
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = optInt(input, "oldTotal", 0);
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));
        String sortType = input.get("sortType") == null ? null : String.valueOf(input.get("sortType"));
        String sortVal = input.get("sortVal") == null ? null : String.valueOf(input.get("sortVal"));

        Map<String, Object> pr = PagingUtil.query(roomMapper, () -> {
            QueryWrapper<AxStudyRoom> q = Wrappers.query();
            q.eq("pid", pid());
            if (search != null && !search.isBlank()) {
                q.like("room_title", search);
            }
            if ("status".equals(sortType) && sortVal != null) {
                q.eq("room_status", Integer.parseInt(sortVal));
            } else {
                q.orderByAsc("room_order").orderByDesc("room_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxStudyRoom> rows = (List<AxStudyRoom>) pr.get("list");
        List<Map<String, Object>> maps = rows.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("_id", r.getId());
            m.put("ROOM_TITLE", r.getRoomTitle());
            m.put("ROOM_STATUS", r.getRoomStatus());
            m.put("ROOM_ORDER", r.getRoomOrder());
            m.put("ROOM_ADD_TIME", TimeUtil.timestamp2Time(r.getRoomAddTime(), "Y-M-D h:m"));
            m.put("ROOM_EDIT_TIME", TimeUtil.timestamp2Time(r.getRoomEditTime(), "Y-M-D h:m"));
            m.put("ROOM_DAYS", JsonUtil.parseList(r.getRoomDays()));
            m.put("leaveDay", studyLeaveDayCount(r.getRoomDays()));
            return m;
        }).collect(Collectors.toList());
        pr.put("list", maps);
        return pr;
    }

    public Map<String, Object> getRoomDetail(String id) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, id));
        if (room == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", room.getId());
        m.put("ROOM_TITLE", room.getRoomTitle());
        m.put("ROOM_DESC", room.getRoomDesc());
        m.put("ROOM_CONTENT", JsonUtil.parseList(room.getRoomContent()));
        m.put("ROOM_STYLE_SET", JsonUtil.parseMap(room.getRoomStyle()));
        m.put("ROOM_FORM_SET", JsonUtil.parseList(room.getRoomFormSet()));
        m.put("ROOM_ORDER", room.getRoomOrder());
        m.put("ROOM_STATUS", room.getRoomStatus());
        m.put("ROOM_DAYS", JsonUtil.parseList(room.getRoomDays()));
        m.put("STUDY_DAYS_SET", studyBizService.getDaysSet(id, TimeUtil.timeYmd(), null));
        return m;
    }

    public List<Map<String, Object>> getDayList(String roomId, String start, String end) {
        return studyBizService.getDaysSet(roomId, start, end);
    }

    public List<Map<String, Object>> getSeatList(String roomId) {
        List<AxStudySeat> seats = seatMapper.selectList(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .orderByAsc(AxStudySeat::getSeatSort)
                .orderByAsc(AxStudySeat::getSeatLabel));
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxStudySeat s : seats) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("_id", s.getId());
            m.put("SEAT_LABEL", s.getSeatLabel());
            m.put("SEAT_SORT", s.getSeatSort());
            m.put("SEAT_ENABLED", s.getSeatEnabled());
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> insertRoom(AxAdmin admin, Map<String, Object> p) {
        String title = must(p, "title");
        int order = optInt(p, "order", 9999);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> daysSet = (List<Map<String, Object>>) p.get("daysSet");
        if (daysSet == null || daysSet.isEmpty()) {
            throw new BizException("请配置可预约日期与时段", ErrorCodes.DATA);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> formSet = (List<Map<String, Object>>) p.get("formSet");
        if (formSet == null) {
            formSet = List.of();
        }
        Object style = p.get("styleSet");
        if (style == null) {
            style = new LinkedHashMap<>();
        }
        String desc = p.get("desc") == null ? "" : String.valueOf(p.get("desc"));
        String id = TimeUtil.makeId();
        long now = TimeUtil.nowMs();
        AxStudyRoom r = new AxStudyRoom();
        r.setId(id);
        r.setPid(pid());
        r.setRoomAdminId(admin.getAdminId());
        r.setRoomTitle(title);
        r.setRoomDesc(desc);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) p.get("content");
        r.setRoomContent(JsonUtil.toJson(content == null ? List.of() : content));
        r.setRoomStyle(JsonUtil.toJson(style));
        r.setRoomDays(JsonUtil.toJson(extractDayKeys(daysSet)));
        r.setRoomFormSet(JsonUtil.toJson(formSet));
        r.setRoomStatus(StudyBizService.ROOM_STATUS_COMM);
        r.setRoomOrder(order);
        r.setRoomAddTime(now);
        r.setRoomEditTime(now);
        roomMapper.insert(r);
        saveSchedule(id, daysSet);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> seats = (List<Map<String, Object>>) p.get("seats");
        if (seats != null) {
            for (Map<String, Object> sn : seats) {
                String label = String.valueOf(sn.get("label"));
                if (label == null || label.isBlank()) {
                    continue;
                }
                addSeatInternal(id, label, optInt(sn, "sort", 0));
            }
        }
        calendarCache.clearAll();
        return Map.of("id", id);
    }

    private void addSeatInternal(String roomId, String label, int sort) {
        AxStudySeat s = new AxStudySeat();
        String sid = TimeUtil.makeId();
        s.setId(sid);
        s.setPid(pid());
        s.setSeatRoomId(roomId);
        s.setSeatLabel(label.trim());
        s.setSeatSort(sort);
        s.setSeatEnabled(1);
        s.setSeatAddTime(TimeUtil.nowMs());
        s.setSeatEditTime(TimeUtil.nowMs());
        seatMapper.insert(s);
    }

    public void editRoom(Map<String, Object> p) {
        String id = must(p, "id");
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, id));
        if (room == null) {
            throw new BizException("自习室不存在", ErrorCodes.DATA);
        }
        room.setRoomTitle(must(p, "title"));
        room.setRoomDesc(p.get("desc") == null ? "" : String.valueOf(p.get("desc")));
        room.setRoomOrder(optInt(p, "order", room.getRoomOrder()));
        Object style = p.get("styleSet");
        if (style != null) {
            room.setRoomStyle(JsonUtil.toJson(style));
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> formSet = (List<Map<String, Object>>) p.get("formSet");
        if (formSet != null) {
            room.setRoomFormSet(JsonUtil.toJson(formSet));
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> daysSet = (List<Map<String, Object>>) p.get("daysSet");
        if (daysSet != null && !daysSet.isEmpty()) {
            room.setRoomDays(JsonUtil.toJson(extractDayKeys(daysSet)));
            saveSchedule(id, daysSet);
        }
        if (p.containsKey("content")) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> content = (List<Map<String, Object>>) p.get("content");
            room.setRoomContent(JsonUtil.toJson(content == null ? List.of() : content));
        }
        room.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.updateById(room);
        calendarCache.clearAll();
    }

    public void delRoom(Map<String, Object> p) {
        String id = must(p, "roomId");
        bookingMapper.delete(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, id));
        seatMapper.delete(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getSeatRoomId, id));
        dayMapper.delete(new LambdaQueryWrapper<AxStudyDay>()
                .eq(AxStudyDay::getPid, pid())
                .eq(AxStudyDay::getStudyDayRoomId, id));
        roomMapper.deleteById(id);
        calendarCache.clearAll();
    }

    public void sortRoom(Map<String, Object> p) {
        String id = must(p, "roomId");
        int sort = optInt(p, "sort", 9999);
        AxStudyRoom r = roomMapper.selectById(id);
        if (r == null) {
            throw new BizException("自习室不存在", ErrorCodes.DATA);
        }
        r.setRoomOrder(sort);
        r.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.updateById(r);
        calendarCache.clearAll();
    }

    public void statusRoom(Map<String, Object> p) {
        String id = must(p, "roomId");
        int status = optInt(p, "status", 1);
        AxStudyRoom r = roomMapper.selectById(id);
        if (r == null) {
            throw new BizException("自习室不存在", ErrorCodes.DATA);
        }
        r.setRoomStatus(status);
        r.setRoomEditTime(TimeUtil.nowMs());
        roomMapper.updateById(r);
        calendarCache.clearAll();
    }

    public void addSeat(Map<String, Object> p) {
        String roomId = must(p, "roomId");
        String label = must(p, "label");
        long exists = seatMapper.selectCount(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .eq(AxStudySeat::getSeatLabel, label.trim()));
        if (exists > 0) {
            throw new BizException("座位编号 [" + label.trim() + "] 已存在", ErrorCodes.DATA);
        }
        addSeatInternal(roomId, label, optInt(p, "sort", 0));
        calendarCache.clearAll();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> batchAddSeat(Map<String, Object> p) {
        String roomId = must(p, "roomId");
        Object labelsObj = p.get("labels");
        if (!(labelsObj instanceof List)) {
            throw new BizException("缺少座位编号列表", ErrorCodes.DATA);
        }
        List<String> labels = ((List<Object>) labelsObj).stream()
                .map(o -> String.valueOf(o).trim())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        if (labels.isEmpty()) {
            throw new BizException("座位编号列表为空", ErrorCodes.DATA);
        }
        if (labels.size() > 200) {
            throw new BizException("单次最多批量添加200个座位", ErrorCodes.DATA);
        }
        List<AxStudySeat> existing = seatMapper.selectList(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .in(AxStudySeat::getSeatLabel, labels));
        Set<String> existSet = existing.stream()
                .map(AxStudySeat::getSeatLabel)
                .collect(Collectors.toSet());
        if (!existSet.isEmpty()) {
            throw new BizException("以下座位已存在: " + String.join(", ", existSet), ErrorCodes.DATA);
        }
        int sort = optInt(p, "sort", 0);
        int added = 0;
        for (String label : labels) {
            addSeatInternal(roomId, label, sort + added);
            added++;
        }
        calendarCache.clearAll();
        return Map.of("added", added);
    }

    public void editSeat(Map<String, Object> p) {
        String id = must(p, "id");
        AxStudySeat s = seatMapper.selectOne(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getId, id));
        if (s == null) {
            throw new BizException("座位不存在", ErrorCodes.DATA);
        }
        if (p.containsKey("label")) {
            String newLabel = String.valueOf(p.get("label")).trim();
            if (newLabel.isEmpty()) {
                throw new BizException("座位编号不能为空", ErrorCodes.DATA);
            }
            if (!newLabel.equals(s.getSeatLabel())) {
                long dup = seatMapper.selectCount(new LambdaQueryWrapper<AxStudySeat>()
                        .eq(AxStudySeat::getPid, pid())
                        .eq(AxStudySeat::getSeatRoomId, s.getSeatRoomId())
                        .eq(AxStudySeat::getSeatLabel, newLabel)
                        .ne(AxStudySeat::getId, id));
                if (dup > 0) {
                    throw new BizException("座位编号 [" + newLabel + "] 已存在", ErrorCodes.DATA);
                }
            }
            s.setSeatLabel(newLabel);
        }
        if (p.containsKey("enabled")) {
            s.setSeatEnabled(optInt(p, "enabled", 1));
        }
        if (p.containsKey("sort")) {
            s.setSeatSort(optInt(p, "sort", 0));
        }
        s.setSeatEditTime(TimeUtil.nowMs());
        seatMapper.updateById(s);
        calendarCache.clearAll();
    }

    /** 取消某时段全部座位预约（后台），与活动预约 cancelJoinByTimeMark 类似 */
    public void cancelBookingsByTimeMark(Map<String, Object> p) {
        String roomId = p.get("meetId") != null && !String.valueOf(p.get("meetId")).isBlank()
                ? String.valueOf(p.get("meetId"))
                : must(p, "roomId");
        String timeMark = must(p, "timeMark");
        String reason = p.get("reason") == null ? "管理员取消该时段全部预约" : String.valueOf(p.get("reason"));
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookTimeMark, timeMark)
                .eq(AxStudyBooking::getBookStatus, StudyBizService.BOOK_OK));
        for (AxStudyBooking b : list) {
            b.setBookStatus(StudyBizService.BOOK_ADMIN);
            b.setBookEditTime(TimeUtil.nowMs());
            bookingMapper.updateById(b);
        }
        calendarCache.clearAll();
    }

    public void delSeat(Map<String, Object> p) {
        String id = must(p, "id");
        long cnt = bookingMapper.selectCount(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookSeatId, id)
                .eq(AxStudyBooking::getBookStatus, StudyBizService.BOOK_OK));
        if (cnt > 0) {
            throw new BizException("该座位存在未取消的预约，无法删除", ErrorCodes.DATA);
        }
        seatMapper.deleteById(id);
        calendarCache.clearAll();
    }
}
