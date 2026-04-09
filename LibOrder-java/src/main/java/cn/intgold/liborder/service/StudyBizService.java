package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyBizService {

    public static final int ROOM_STATUS_COMM = 1;
    public static final int BOOK_OK = MeetBizService.JOIN_STATUS_SUCC;
    public static final int BOOK_CANCEL = MeetBizService.JOIN_STATUS_CANCEL;
    public static final int BOOK_ADMIN = MeetBizService.JOIN_STATUS_ADMIN_CANCEL;

    private final AxStudyRoomMapper roomMapper;
    private final AxStudySeatMapper seatMapper;
    private final AxStudyDayMapper dayMapper;
    private final AxStudyBookingMapper bookingMapper;
    private final AxUserMapper userMapper;

    public void requireUserPhone(String openId) {
        AxUser u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid())
                .eq(AxUser::getUserMiniOpenid, openId));
        if (u == null || u.getUserMobile() == null || u.getUserMobile().isBlank()) {
            throw new BizException("请先完善个人信息（手机号必填）", ErrorCodes.DATA);
        }
    }

    private String pid() {
        return RequestContext.pid();
    }

    public static String dayFromTimeMark(String timeMark) {
        if (timeMark == null || timeMark.length() < 9) {
            return "";
        }
        return timeMark.substring(1, 5) + "-" + timeMark.substring(5, 7) + "-" + timeMark.substring(7, 9);
    }

    public List<AxStudySeat> listSeatsEnabled(String roomId) {
        return seatMapper.selectList(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .eq(AxStudySeat::getSeatEnabled, 1)
                .orderByAsc(AxStudySeat::getSeatSort)
                .orderByAsc(AxStudySeat::getSeatLabel));
    }

    public Set<String> bookedSeatIds(String roomId, String timeMark) {
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookTimeMark, timeMark)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        Set<String> s = new LinkedHashSet<>();
        for (AxStudyBooking b : list) {
            s.add(b.getBookSeatId());
        }
        return s;
    }

    private static boolean isTimeOverlap(String startA, String endA, String startB, String endB) {
        return startA.compareTo(endB) < 0 && startB.compareTo(endA) < 0;
    }

    private Set<String> bookedSeatIdsByRange(String roomId, String day, String start, String end) {
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookDay, day)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        Set<String> seatIds = new LinkedHashSet<>();
        for (AxStudyBooking b : list) {
            if (isTimeOverlap(start, end, b.getBookTimeStart(), b.getBookTimeEnd())) {
                seatIds.add(b.getBookSeatId());
            }
        }
        return seatIds;
    }

    private boolean hasSeatOverlapBooking(String roomId, String seatId, String day, String start, String end) {
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookSeatId, seatId)
                .eq(AxStudyBooking::getBookDay, day)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        for (AxStudyBooking b : list) {
            if (isTimeOverlap(start, end, b.getBookTimeStart(), b.getBookTimeEnd())) {
                return true;
            }
        }
        return false;
    }

    private boolean userHasOverlapBooking(String userId, String roomId, String day, String start, String end) {
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookUserId, userId)
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookDay, day)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        for (AxStudyBooking b : list) {
            if (isTimeOverlap(start, end, b.getBookTimeStart(), b.getBookTimeEnd())) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getTimeSlotsFromRoom(String roomId) {
        AxStudyRoom room = roomMapper.selectById(roomId);
        if (room == null) return List.of();
        Map<String, Object> style = JsonUtil.parseMap(room.getRoomStyle());
        if (style == null) return List.of();
        Object tsObj = style.get("timeSlots");
        if (!(tsObj instanceof List)) return List.of();
        List<Map<String, Object>> slots = new ArrayList<>();
        for (Object o : (List<?>) tsObj) {
            if (o instanceof Map) {
                Map<String, Object> slot = new LinkedHashMap<>((Map<String, Object>) o);
                slot.putIfAbsent("status", 1);
                slots.add(slot);
            }
        }
        return slots;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findEnabledSlotContains(String roomId, String day, String start, String end) {
        List<Map<String, Object>> slots = getTimeSlotsFromRoom(roomId);
        for (Map<String, Object> t : slots) {
            String ts = String.valueOf(t.get("start"));
            String te = String.valueOf(t.get("end"));
            if (start.compareTo(ts) >= 0 && end.compareTo(te) <= 0 && start.compareTo(end) < 0) {
                return t;
            }
        }
        return null;
    }

    public List<Map<String, Object>> getDaysSet(String roomId, String startDay, String endDay) {
        LambdaQueryWrapper<AxStudyDay> w = new LambdaQueryWrapper<AxStudyDay>()
                .eq(AxStudyDay::getPid, pid())
                .eq(AxStudyDay::getStudyDayRoomId, roomId);
        if (startDay != null && endDay != null) {
            if (startDay.equals(endDay)) {
                w.eq(AxStudyDay::getStudyDayStr, startDay);
            } else {
                w.between(AxStudyDay::getStudyDayStr, startDay, endDay);
            }
        } else if (startDay != null) {
            w.ge(AxStudyDay::getStudyDayStr, startDay);
        } else if (endDay != null) {
            w.le(AxStudyDay::getStudyDayStr, endDay);
        }
        w.orderByAsc(AxStudyDay::getStudyDayStr);
        List<AxStudyDay> days = dayMapper.selectList(w);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxStudyDay d : days) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("day", d.getStudyDayStr());
            node.put("dayDesc", d.getStudyDayDesc());
            node.put("times", JsonUtil.parseListMap(d.getStudyTimesJson()));
            out.add(node);
        }
        return out;
    }

    public Map<String, Object> getRoomWithDays(String roomPk, String anchorDay) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, roomPk));
        if (room == null) {
            return null;
        }
        Map<String, Object> m = roomToMap(room);
        m.put("STUDY_DAYS_SET", getDaysSet(roomPk, anchorDay, null));
        return m;
    }

    public Map<String, Object> getTimeNode(Map<String, Object> room, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> set = (List<Map<String, Object>>) room.get("STUDY_DAYS_SET");
        if (set == null) {
            return null;
        }
        for (Map<String, Object> d : set) {
            if (!day.equals(String.valueOf(d.get("day")))) {
                continue;
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> times = (List<Map<String, Object>>) d.get("times");
            if (times == null) {
                return null;
            }
            for (Map<String, Object> t : times) {
                if (timeMark.equals(String.valueOf(t.get("mark")))) {
                    return t;
                }
            }
        }
        return null;
    }

    public Map<String, Object> getDayNode(Map<String, Object> room, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> set = (List<Map<String, Object>>) room.get("STUDY_DAYS_SET");
        if (set == null) {
            return null;
        }
        for (Map<String, Object> d : set) {
            if (day.equals(String.valueOf(d.get("day")))) {
                return d;
            }
        }
        return null;
    }

    public void checkSlot(String roomPk, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        Map<String, Object> room = getRoomWithDays(roomPk, day);
        if (room == null) {
            throw new BizException("自习室不存在");
        }
        Map<String, Object> timeSet = getTimeNode(room, timeMark);
        Map<String, Object> daySet = getDayNode(room, timeMark);
        if (timeSet == null || daySet == null) {
            throw new BizException("时段不存在");
        }
        int st = ((Number) timeSet.getOrDefault("status", 0)).intValue();
        if (st != 1) {
            throw new BizException("该时段未开放预约");
        }
        String now = TimeUtil.timeYmdHms();
        String startTime = daySet.get("day") + " " + timeSet.get("start") + ":00";
        if (now.compareTo(startTime) > 0) {
            throw new BizException("该时段已开始，无法预约");
        }
    }

    public void beforeBook(String userId, String roomId, String timeMark, String seatId) {
        checkSlot(roomId, timeMark);
        Map<String, Object> full = getRoomWithDays(roomId, dayFromTimeMark(timeMark));
        Map<String, Object> daySet = getDayNode(full, timeMark);
        Map<String, Object> timeSet = getTimeNode(full, timeMark);
        if (daySet == null || timeSet == null) {
            throw new BizException("时段不存在");
        }
        String day = String.valueOf(daySet.get("day"));
        String start = String.valueOf(timeSet.get("start"));
        String end = String.valueOf(timeSet.get("end"));
        AxStudySeat seat = seatMapper.selectOne(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getId, seatId)
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .eq(AxStudySeat::getSeatEnabled, 1));
        if (seat == null) {
            throw new BizException("座位不存在或已停用");
        }
        if (hasSeatOverlapBooking(roomId, seatId, day, start, end)) {
            throw new BizException("该座位已被预约");
        }
        if (userHasOverlapBooking(userId, roomId, day, start, end)) {
            throw new BizException("您在该时间区间已有预约");
        }
    }

    public void beforeBookRange(String userId, String roomId, String day, String start, String end, String seatId) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, roomId)
                .in(AxStudyRoom::getRoomStatus, List.of(ROOM_STATUS_COMM, 9)));
        if (room == null) {
            throw new BizException("自习室不存在");
        }
        if (start == null || end == null || start.compareTo(end) >= 0) {
            throw new BizException("预约时间区间不正确");
        }
        Map<String, Object> slot = findEnabledSlotContains(roomId, day, start, end);
        if (slot == null) {
            throw new BizException("所选时间不在可预约时段内");
        }
        String now = TimeUtil.timeYmdHms();
        String endFull = day + " " + end + ":00";
        if (now.compareTo(endFull) > 0) {
            throw new BizException("该时段已结束，无法预约");
        }

        AxStudySeat seat = seatMapper.selectOne(new LambdaQueryWrapper<AxStudySeat>()
                .eq(AxStudySeat::getPid, pid())
                .eq(AxStudySeat::getId, seatId)
                .eq(AxStudySeat::getSeatRoomId, roomId)
                .eq(AxStudySeat::getSeatEnabled, 1));
        if (seat == null) {
            throw new BizException("座位不存在或已停用");
        }
        if (hasSeatOverlapBooking(roomId, seatId, day, start, end)) {
            throw new BizException("该座位该时间段已被预约");
        }
        if (userHasOverlapBooking(userId, roomId, day, start, end)) {
            throw new BizException("您在该时间区间已有预约");
        }
    }

    public Map<String, Object> book(String userId, String roomId, String timeMark, String seatId, List<Map<String, Object>> forms) {
        beforeBook(userId, roomId, timeMark, seatId);
        AxStudyRoom room = roomMapper.selectById(roomId);
        AxStudySeat seat = seatMapper.selectById(seatId);
        Map<String, Object> full = getRoomWithDays(roomId, dayFromTimeMark(timeMark));
        Map<String, Object> daySet = getDayNode(full, timeMark);
        Map<String, Object> timeSet = getTimeNode(full, timeMark);
        String jid = TimeUtil.makeId();
        AxStudyBooking b = new AxStudyBooking();
        b.setId(jid);
        b.setPid(pid());
        b.setBookUserId(userId);
        b.setBookRoomId(roomId);
        b.setBookRoomTitle(room.getRoomTitle());
        b.setBookSeatId(seatId);
        b.setBookSeatLabel(seat.getSeatLabel());
        b.setBookDay(String.valueOf(daySet.get("day")));
        b.setBookTimeStart(String.valueOf(timeSet.get("start")));
        b.setBookTimeEnd(String.valueOf(timeSet.get("end")));
        b.setBookTimeMark(timeMark);
        b.setBookStartTime(TimeUtil.time2Timestamp(b.getBookDay() + " " + b.getBookTimeStart() + ":00"));
        b.setBookForms(JsonUtil.toJson(forms == null ? List.of() : forms));
        b.setBookStatus(BOOK_OK);
        b.setBookCode(RandomUtil.randomNumbers(12));
        b.setBookAddTime(TimeUtil.nowMs());
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.insert(b);
        return Map.of("result", "ok", "bookId", jid);
    }

    public Map<String, Object> bookRange(String userId, String roomId, String day, String start, String end, String seatId, List<Map<String, Object>> forms) {
        beforeBookRange(userId, roomId, day, start, end, seatId);
        AxStudyRoom room = roomMapper.selectById(roomId);
        AxStudySeat seat = seatMapper.selectById(seatId);
        String mark = "R" + day.replace("-", "") + start.replace(":", "") + end.replace(":", "") + RandomUtil.randomStringUpper(6);
        String jid = TimeUtil.makeId();
        AxStudyBooking b = new AxStudyBooking();
        b.setId(jid);
        b.setPid(pid());
        b.setBookUserId(userId);
        b.setBookRoomId(roomId);
        b.setBookRoomTitle(room.getRoomTitle());
        b.setBookSeatId(seatId);
        b.setBookSeatLabel(seat.getSeatLabel());
        b.setBookDay(day);
        b.setBookTimeStart(start);
        b.setBookTimeEnd(end);
        b.setBookTimeMark(mark);
        b.setBookStartTime(TimeUtil.time2Timestamp(day + " " + start + ":00"));
        b.setBookForms(JsonUtil.toJson(forms == null ? List.of() : forms));
        b.setBookStatus(BOOK_OK);
        b.setBookCode(RandomUtil.randomNumbers(12));
        b.setBookAddTime(TimeUtil.nowMs());
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.insert(b);
        return Map.of("result", "ok", "bookId", jid);
    }

    public void cancelMyBook(String userId, String bookId) {
        AxStudyBooking b = bookingMapper.selectOne(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getId, bookId)
                .eq(AxStudyBooking::getBookUserId, userId)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        if (b == null) {
            throw new BizException("未找到可取消的预约");
        }
        String day = b.getBookDay();
        String startStr = b.getBookTimeStart();
        String mark = b.getBookTimeMark();
        if (mark != null && mark.startsWith("R")) {
            // range booking: start/end stored directly on the booking record
            if (day == null || startStr == null) {
                throw new BizException("预约数据异常");
            }
        } else {
            // fixed-slot booking: look up from room schedule
            Map<String, Object> full = getRoomWithDays(b.getBookRoomId(), day);
            Map<String, Object> timeSet = getTimeNode(full, mark);
            Map<String, Object> daySet = getDayNode(full, mark);
            if (timeSet == null || daySet == null) {
                throw new BizException("时段数据异常");
            }
            day = String.valueOf(daySet.get("day"));
            startStr = String.valueOf(timeSet.get("start"));
        }
        long startTime = TimeUtil.time2Timestamp(day + " " + startStr + ":00");
        if (TimeUtil.nowMs() > startTime) {
            throw new BizException("该时段已开始，无法取消");
        }
        b.setBookStatus(BOOK_CANCEL);
        b.setBookEditTime(TimeUtil.nowMs());
        bookingMapper.updateById(b);
    }

    public Map<String, Object> getMyBookDetail(String userId, String bookId) {
        AxStudyBooking b = bookingMapper.selectOne(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getId, bookId)
                .eq(AxStudyBooking::getBookUserId, userId));
        if (b == null) {
            return null;
        }
        return bookingToMap(b);
    }

    public List<Map<String, Object>> getMyBookSomeday(String userId, String day) {
        List<AxStudyBooking> list = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookUserId, userId)
                .eq(AxStudyBooking::getBookDay, day)
                .orderByAsc(AxStudyBooking::getBookTimeStart)
                .orderByDesc(AxStudyBooking::getBookAddTime));
        return list.stream().map(this::bookingToMap).collect(Collectors.toList());
    }

    public Map<String, Object> getRoomListUser(Map<String, Object> input) {
        int page = ((Number) input.getOrDefault("page", 1)).intValue();
        int size = input.get("size") == null ? 20 : ((Number) input.get("size")).intValue();
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = input.get("oldTotal") == null ? 0 : ((Number) input.get("oldTotal")).intValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));

        String like = PagingUtil.like(search);
        Map<String, Object> pageResult = PagingUtil.query(roomMapper, () -> {
            QueryWrapper<AxStudyRoom> q = Wrappers.query();
            q.eq("pid", pid()).eq("room_status", ROOM_STATUS_COMM);
            if (like != null) {
                q.like("room_title", search);
            }
            q.orderByAsc("room_order").orderByDesc("room_add_time");
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxStudyRoom> list = (List<AxStudyRoom>) pageResult.get("list");
        List<Map<String, Object>> maps = new ArrayList<>();
        for (AxStudyRoom r : list) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("_id", r.getId());
            mm.put("ROOM_TITLE", r.getRoomTitle());
            mm.put("ROOM_DESC", r.getRoomDesc());
            mm.put("ROOM_STYLE_SET", JsonUtil.parseMap(r.getRoomStyle()));
            mm.put("openRule", roomLeaveDayCount(r.getRoomDays()) + "天可预约");
            maps.add(mm);
        }
        pageResult.put("list", maps);
        return pageResult;
    }

    public Map<String, Object> viewRoom(String roomPk) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, roomPk)
                .in(AxStudyRoom::getRoomStatus, List.of(ROOM_STATUS_COMM, 9)));
        if (room == null) {
            return null;
        }
        List<Map<String, Object>> timeSlots = getTimeSlotsFromRoom(roomPk);
        Map<String, Object> ret = new LinkedHashMap<>();
        ret.put("ROOM_TITLE", room.getRoomTitle());
        ret.put("ROOM_CONTENT", JsonUtil.parseList(room.getRoomContent()));
        ret.put("ROOM_DESC", room.getRoomDesc());
        ret.put("TIME_SLOTS", timeSlots);
        ret.put("ROOM_STATUS", room.getRoomStatus());
        return ret;
    }

    private static int hhmm2min(String hhmm) {
        String[] p = hhmm.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    private int freeMinutesForSeat(List<AxStudyBooking> dayBookings, String seatId,
                                   String slotStart, String slotEnd) {
        int ss = hhmm2min(slotStart), se = hhmm2min(slotEnd);
        List<int[]> ranges = new ArrayList<>();
        for (AxStudyBooking b : dayBookings) {
            if (!seatId.equals(b.getBookSeatId())) continue;
            int bs = Math.max(hhmm2min(b.getBookTimeStart()), ss);
            int be = Math.min(hhmm2min(b.getBookTimeEnd()), se);
            if (bs < be) ranges.add(new int[]{bs, be});
        }
        ranges.sort(Comparator.comparingInt(a -> a[0]));
        int bookedMin = 0;
        int maxEnd = ss;
        for (int[] r : ranges) {
            int s = Math.max(r[0], maxEnd);
            if (s < r[1]) {
                bookedMin += r[1] - s;
                maxEnd = Math.max(maxEnd, r[1]);
            }
        }
        return (se - ss) - bookedMin;
    }

    public Map<String, Object> viewRoomDaySeats(String roomPk, String day) {
        List<AxStudySeat> seats = listSeatsEnabled(roomPk);
        List<Map<String, Object>> timeSlots = getTimeSlotsFromRoom(roomPk);
        if (timeSlots.isEmpty()) {
            return Map.of("times", List.of());
        }
        List<AxStudyBooking> dayBookings = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomPk)
                .eq(AxStudyBooking::getBookDay, day)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        String now = TimeUtil.timeYmdHms();
        List<Map<String, Object>> outTimes = new ArrayList<>();
        for (Map<String, Object> ts : timeSlots) {
            Map<String, Object> timeNode = new LinkedHashMap<>(ts);
            String start = String.valueOf(timeNode.get("start"));
            String end = String.valueOf(timeNode.get("end"));
            String endFull = day + " " + end + ":00";
            boolean expired = now.compareTo(endFull) > 0;
            if (expired) {
                timeNode.put("error", "预约结束");
            }
            List<Map<String, Object>> seatOpts = new ArrayList<>();
            for (AxStudySeat s : seats) {
                Map<String, Object> sn = new LinkedHashMap<>();
                sn.put("_id", s.getId());
                sn.put("SEAT_LABEL", s.getSeatLabel());
                if (expired) {
                    sn.put("free", false);
                    sn.put("status", "expired");
                } else {
                    int freeMin = freeMinutesForSeat(dayBookings, s.getId(), start, end);
                    if (freeMin < 10) {
                        sn.put("free", false);
                        sn.put("status", "booked");
                    } else {
                        int totalMin = hhmm2min(end) - hhmm2min(start);
                        boolean partial = freeMin < totalMin;
                        sn.put("free", true);
                        sn.put("status", partial ? "partial" : "free");
                        if (partial) {
                            sn.put("freeMin", freeMin);
                        }
                    }
                }
                seatOpts.add(sn);
            }
            timeNode.put("seats", seatOpts);
            outTimes.add(timeNode);
        }
        return Map.of("day", day, "times", outTimes);
    }

    private void checkSlotTimeNotStarted(Map<String, Object> room, String timeMark) {
        Map<String, Object> timeSet = getTimeNode(room, timeMark);
        Map<String, Object> daySet = getDayNode(room, timeMark);
        if (daySet == null || timeSet == null) {
            throw new BizException("时段错误");
        }
        String now = TimeUtil.timeYmdHms();
        String startTime = daySet.get("day") + " " + timeSet.get("start") + ":00";
        if (now.compareTo(startTime) > 0) {
            throw new BizException("已开始");
        }
    }

    public Map<String, Object> detailForJoin(String userId, String roomId, String timeMark, String seatId) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, roomId)
                .in(AxStudyRoom::getRoomStatus, List.of(ROOM_STATUS_COMM, 9)));
        if (room == null) {
            return null;
        }
        AxStudySeat seat = seatMapper.selectById(seatId);
        if (seat == null || !seat.getSeatRoomId().equals(roomId)) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("MEET_TITLE", room.getRoomTitle() + " · " + seat.getSeatLabel());
        m.put("ROOM_TITLE", room.getRoomTitle());
        m.put("SEAT_LABEL", seat.getSeatLabel());
        m.put("MEET_FORM_SET", JsonUtil.parseList(room.getRoomFormSet()));
        m.put("STUDY_FORM_SET", JsonUtil.parseList(room.getRoomFormSet()));
        Map<String, Object> full = getRoomWithDays(roomId, dayFromTimeMark(timeMark));
        Map<String, Object> daySet = getDayNode(full, timeMark);
        Map<String, Object> timeSet = getTimeNode(full, timeMark);
        if (daySet != null && timeSet != null) {
            m.put("dayDesc", TimeUtil.fmtDateChn(String.valueOf(daySet.get("day"))) + " "
                    + timeSet.get("start") + "～" + timeSet.get("end") + " · 座位 " + seat.getSeatLabel());
        }
        m.put("myForms", List.of());
        return m;
    }

    public Map<String, Object> detailForJoinRange(String userId, String roomId, String day, String start, String end, String seatId) {
        AxStudyRoom room = roomMapper.selectOne(new LambdaQueryWrapper<AxStudyRoom>()
                .eq(AxStudyRoom::getPid, pid())
                .eq(AxStudyRoom::getId, roomId)
                .in(AxStudyRoom::getRoomStatus, List.of(ROOM_STATUS_COMM, 9)));
        if (room == null) {
            return null;
        }
        AxStudySeat seat = seatMapper.selectById(seatId);
        if (seat == null || !seat.getSeatRoomId().equals(roomId)) {
            return null;
        }
        Map<String, Object> slot = findEnabledSlotContains(roomId, day, start, end);
        if (slot == null) {
            throw new BizException("所选时间不在可预约时段内");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("MEET_TITLE", room.getRoomTitle() + " · " + seat.getSeatLabel());
        m.put("ROOM_TITLE", room.getRoomTitle());
        m.put("SEAT_LABEL", seat.getSeatLabel());
        m.put("MEET_FORM_SET", JsonUtil.parseList(room.getRoomFormSet()));
        m.put("STUDY_FORM_SET", JsonUtil.parseList(room.getRoomFormSet()));
        m.put("day", day);
        m.put("start", start);
        m.put("end", end);
        m.put("slotStart", String.valueOf(slot.get("start")));
        m.put("slotEnd", String.valueOf(slot.get("end")));
        m.put("dayDesc", TimeUtil.fmtDateChn(day) + " " + start + "～" + end + " · 座位 " + seat.getSeatLabel());
        m.put("myForms", List.of());

        List<AxStudyBooking> seatBookings = bookingMapper.selectList(new LambdaQueryWrapper<AxStudyBooking>()
                .eq(AxStudyBooking::getPid, pid())
                .eq(AxStudyBooking::getBookRoomId, roomId)
                .eq(AxStudyBooking::getBookSeatId, seatId)
                .eq(AxStudyBooking::getBookDay, day)
                .eq(AxStudyBooking::getBookStatus, BOOK_OK));
        List<Map<String, String>> bookedRanges = new ArrayList<>();
        for (AxStudyBooking bk : seatBookings) {
            bookedRanges.add(Map.of("start", bk.getBookTimeStart(), "end", bk.getBookTimeEnd()));
        }
        m.put("bookedRanges", bookedRanges);

        return m;
    }

    public Map<String, Object> getMyBookList(String userId, Map<String, Object> input) {
        int page = ((Number) input.getOrDefault("page", 1)).intValue();
        int size = input.get("size") == null ? 20 : ((Number) input.get("size")).intValue();
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = input.get("oldTotal") == null ? 0 : ((Number) input.get("oldTotal")).intValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));
        String sortType = input.get("sortType") == null ? null : String.valueOf(input.get("sortType"));

        Map<String, Object> pageResult = PagingUtil.query(bookingMapper, () -> {
            QueryWrapper<AxStudyBooking> q = Wrappers.query();
            q.eq("pid", pid()).eq("book_user_id", userId);
            if (search != null && !search.isBlank()) {
                q.and(w -> w.like("book_room_title", search).or().like("book_seat_label", search));
            }
            if ("timedesc".equals(sortType)) {
                q.orderByDesc("book_day", "book_time_start", "book_add_time");
            } else if ("timeasc".equals(sortType)) {
                q.orderByAsc("book_day", "book_time_start", "book_add_time");
            } else if ("today".equals(sortType)) {
                q.eq("book_day", TimeUtil.timeYmd());
            } else if ("tomorrow".equals(sortType)) {
                q.eq("book_day", TimeUtil.timeYmdPlusSeconds(86400));
            } else if ("succ".equals(sortType)) {
                q.eq("book_status", BOOK_OK);
            } else if ("cancel".equals(sortType)) {
                q.in("book_status", List.of(BOOK_CANCEL, BOOK_ADMIN));
            } else {
                q.orderByDesc("book_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxStudyBooking> list = (List<AxStudyBooking>) pageResult.get("list");
        String now = TimeUtil.timeYmdHm();
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxStudyBooking j : list) {
            Map<String, Object> m = bookingToMap(j);
            String end = j.getBookDay() + " " + j.getBookTimeEnd();
            m.put("isTimeout", now.compareTo(end) > 0 ? 1 : 0);
            m.put("BOOK_DAY", TimeUtil.fmtDateChn(j.getBookDay()) + " (" + TimeUtil.week(j.getBookDay()) + ")");
            m.put("BOOK_ADD_TIME", TimeUtil.timestamp2Time(j.getBookAddTime(), "Y-M-D h:m"));
            m.put("BOOK_STATUS_DESC", bookStatusDesc(j.getBookStatus()));
            out.add(m);
        }
        pageResult.put("list", out);
        return pageResult;
    }

    private static String bookStatusDesc(int s) {
        return switch (s) {
            case BOOK_OK -> "预约成功";
            case BOOK_CANCEL -> "已取消";
            case BOOK_ADMIN -> "系统取消";
            default -> "unknown";
        };
    }

    private Map<String, Object> bookingToMap(AxStudyBooking j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", j.getId());
        m.put("BOOK_ROOM_ID", j.getBookRoomId());
        m.put("BOOK_ROOM_TITLE", j.getBookRoomTitle());
        m.put("BOOK_SEAT_ID", j.getBookSeatId());
        m.put("BOOK_SEAT_LABEL", j.getBookSeatLabel());
        m.put("BOOK_DAY", j.getBookDay());
        m.put("BOOK_TIME_START", j.getBookTimeStart());
        m.put("BOOK_TIME_END", j.getBookTimeEnd());
        m.put("BOOK_TIME_MARK", j.getBookTimeMark());
        m.put("BOOK_STATUS", j.getBookStatus());
        m.put("BOOK_CODE", j.getBookCode());
        m.put("BOOK_ADD_TIME", j.getBookAddTime());
        m.put("BOOK_FORMS", JsonUtil.parseListMap(j.getBookForms()));
        return m;
    }

    private Map<String, Object> roomToMap(AxStudyRoom r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", r.getId());
        m.put("ROOM_TITLE", r.getRoomTitle());
        m.put("ROOM_DESC", r.getRoomDesc());
        m.put("ROOM_CONTENT", JsonUtil.parseList(r.getRoomContent()));
        m.put("ROOM_STYLE_SET", JsonUtil.parseMap(r.getRoomStyle()));
        m.put("ROOM_FORM_SET", JsonUtil.parseList(r.getRoomFormSet()));
        m.put("ROOM_STATUS", r.getRoomStatus());
        m.put("ROOM_ORDER", r.getRoomOrder());
        m.put("ROOM_DAYS", JsonUtil.parseList(r.getRoomDays()));
        return m;
    }

    private static int roomLeaveDayCount(String roomDaysJson) {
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
}