package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxDay;
import cn.intgold.liborder.entity.AxJoin;
import cn.intgold.liborder.entity.AxMeet;
import cn.intgold.liborder.mapper.AxDayMapper;
import cn.intgold.liborder.mapper.AxJoinMapper;
import cn.intgold.liborder.mapper.AxMeetMapper;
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
public class MeetBizService {

    public static final int MEET_STATUS_COMM = 1;
    public static final int MEET_STATUS_OVER = 9;
    public static final int JOIN_STATUS_SUCC = 1;
    public static final int JOIN_STATUS_CANCEL = 10;
    public static final int JOIN_STATUS_ADMIN_CANCEL = 99;

    private final AxMeetMapper meetMapper;
    private final AxDayMapper dayMapper;
    private final AxJoinMapper joinMapper;
    private final CalendarCache calendarCache;

    private String pid() {
        return RequestContext.pid();
    }

    public void statJoinCnt(String meetId, String timeMark) {
        QueryWrapper<AxJoin> q = new QueryWrapper<>();
        q.select("join_status", "COUNT(*) AS cnt")
                .eq("pid", pid())
                .eq("join_meet_id", meetId)
                .eq("join_meet_time_mark", timeMark)
                .groupBy("join_status");
        List<Map<String, Object>> rows = joinMapper.selectMaps(q);
        int succ = 0, cancel = 0, adminCancel = 0;
        for (Map<String, Object> r : rows) {
            Object s = r.get("join_status");
            int st = s instanceof Number ? ((Number) s).intValue() : Integer.parseInt(String.valueOf(s));
            int cnt = ((Number) r.get("cnt")).intValue();
            if (st == JOIN_STATUS_SUCC) {
                succ = cnt;
            } else if (st == JOIN_STATUS_CANCEL) {
                cancel = cnt;
            } else if (st == JOIN_STATUS_ADMIN_CANCEL) {
                adminCancel = cnt;
            }
        }
        Map<String, Object> stat = new LinkedHashMap<>();
        stat.put("succCnt", succ);
        stat.put("cancelCnt", cancel);
        stat.put("adminCancelCnt", adminCancel);

        String day = dayFromTimeMark(timeMark);
        AxDay d = dayMapper.selectOne(new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .eq(AxDay::getDayMeetId, meetId)
                .eq(AxDay::getDayStr, day));
        if (d == null) {
            return;
        }
        List<Map<String, Object>> times = JsonUtil.parseListMap(d.getTimesJson());
        boolean changed = false;
        for (Map<String, Object> t : times) {
            if (timeMark.equals(String.valueOf(t.get("mark")))) {
                t.put("stat", stat);
                changed = true;
                break;
            }
        }
        if (changed) {
            d.setTimesJson(JsonUtil.toJson(times));
            d.setDayEditTime(TimeUtil.nowMs());
            dayMapper.updateById(d);
        }
    }

    public String dayFromTimeMark(String timeMark) {
        if (timeMark == null || timeMark.length() < 9) {
            return "";
        }
        return timeMark.substring(1, 5) + "-" + timeMark.substring(5, 7) + "-" + timeMark.substring(7, 9);
    }

    public List<Map<String, Object>> getDaysSet(String meetId, String startDay, String endDay) {
        LambdaQueryWrapper<AxDay> w = new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .eq(AxDay::getDayMeetId, meetId);
        if (startDay != null && endDay != null) {
            if (startDay.equals(endDay)) {
                w.eq(AxDay::getDayStr, startDay);
            } else {
                w.between(AxDay::getDayStr, startDay, endDay);
            }
        } else if (startDay != null) {
            w.ge(AxDay::getDayStr, startDay);
        } else if (endDay != null) {
            w.le(AxDay::getDayStr, endDay);
        }
        w.orderByAsc(AxDay::getDayStr);
        List<AxDay> days = dayMapper.selectList(w);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxDay d : days) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("day", d.getDayStr());
            node.put("dayDesc", d.getDayDesc());
            List<Map<String, Object>> times = JsonUtil.parseListMap(d.getTimesJson());
            for (Map<String, Object> t : times) {
                ensureStat(t);
            }
            node.put("times", times);
            out.add(node);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private void ensureStat(Map<String, Object> timeNode) {
        Object st = timeNode.get("stat");
        if (!(st instanceof Map)) {
            Map<String, Object> stat = new LinkedHashMap<>();
            stat.put("succCnt", 0);
            stat.put("cancelCnt", 0);
            stat.put("adminCancelCnt", 0);
            timeNode.put("stat", stat);
        }
    }

    public Map<String, Object> getMeetWithDays(String meetPk, String anchorDay) {
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetPk));
        if (meet == null) {
            return null;
        }
        Map<String, Object> m = meetToMap(meet);
        m.put("MEET_DAYS_SET", getDaysSet(meetPk, anchorDay, anchorDay));
        return m;
    }

    public Map<String, Object> getMeetWithDaysRange(String meetPk, String fromDay) {
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetPk));
        if (meet == null) {
            return null;
        }
        Map<String, Object> m = meetToMap(meet);
        m.put("MEET_DAYS_SET", getDaysSet(meetPk, fromDay, null));
        return m;
    }

    public Map<String, Object> getDaySetByTimeMark(Map<String, Object> meet, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> set = (List<Map<String, Object>>) meet.get("MEET_DAYS_SET");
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

    @SuppressWarnings("unchecked")
    public Map<String, Object> getTimeSetByTimeMark(Map<String, Object> meet, String timeMark) {
        Map<String, Object> daySet = getDaySetByTimeMark(meet, timeMark);
        if (daySet == null) {
            return null;
        }
        List<Map<String, Object>> times = (List<Map<String, Object>>) daySet.get("times");
        if (times == null) {
            return null;
        }
        for (Map<String, Object> t : times) {
            if (timeMark.equals(String.valueOf(t.get("mark")))) {
                return t;
            }
        }
        return null;
    }

    public void checkMeetTimeControl(Map<String, Object> meet, String timeMark) {
        Map<String, Object> daySet = getDaySetByTimeMark(meet, timeMark);
        Map<String, Object> timeSet = getTimeSetByTimeMark(meet, timeMark);
        if (daySet == null || timeSet == null) {
            throw new BizException("预约时段设置错误day&time");
        }
        ensureStat(timeSet);
        @SuppressWarnings("unchecked")
        Map<String, Object> stat = (Map<String, Object>) timeSet.get("stat");
        int succCnt = ((Number) stat.get("succCnt")).intValue();

        int status = ((Number) timeSet.getOrDefault("status", 0)).intValue();
        if (status == 0) {
            throw new BizException("该时段预约已经关闭，请选择其他");
        }
        boolean isLimit = Boolean.TRUE.equals(timeSet.get("isLimit"))
                || (timeSet.get("isLimit") instanceof Number && ((Number) timeSet.get("isLimit")).intValue() == 1);
        if (isLimit) {
            int limit = ((Number) timeSet.getOrDefault("limit", 0)).intValue();
            if (succCnt >= limit) {
                throw new BizException("该时段预约人员已满，请选择其他");
            }
        }
    }

    public void checkMeetEndSet(Map<String, Object> meet, String timeMark) {
        Map<String, Object> daySet = getDaySetByTimeMark(meet, timeMark);
        Map<String, Object> timeSet = getTimeSetByTimeMark(meet, timeMark);
        if (daySet == null || timeSet == null) {
            throw new BizException("预约截止规则错误, 预约项目不存在");
        }
        String now = TimeUtil.timeYmdHms();
        String startTime = daySet.get("day") + " " + timeSet.get("start") + ":00";
        if (now.compareTo(startTime) > 0) {
            throw new BizException("该时段已开始，无法预约，请选择其他");
        }
    }

    public void checkMeetLimitSet(String userId, Map<String, Object> meet, String timeMark) {
        String meetId = String.valueOf(meet.get("_id"));
        long cnt = joinMapper.selectCount(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId)
                .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinStatus, JOIN_STATUS_SUCC));
        if (cnt >= 1) {
            throw new BizException("您本时段已经预约，无须重复预约");
        }
    }

    public void checkMeetRules(String userId, String meetId, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        Map<String, Object> meet = getMeetWithDays(meetId, day);
        if (meet == null) {
            throw new BizException("预约时段选择错误，请重新选择");
        }
        checkMeetTimeControl(meet, timeMark);
        checkMeetEndSet(meet, timeMark);
        checkMeetLimitSet(userId, meet, timeMark);
    }

    public void beforeJoin(String userId, String meetId, String timeMark) {
        checkMeetRules(userId, meetId, timeMark);
    }

    public Map<String, Object> join(String userId, String meetId, String timeMark, List<Map<String, Object>> forms) {
        String day = dayFromTimeMark(timeMark);
        Map<String, Object> meet = getMeetWithDays(meetId, day);
        if (meet == null) {
            throw new BizException("预约时段选择错误1，请重新选择");
        }
        Map<String, Object> daySet = getDaySetByTimeMark(meet, timeMark);
        Map<String, Object> timeSet = getTimeSetByTimeMark(meet, timeMark);
        if (daySet == null) {
            throw new BizException("预约时段选择错误2，请重新选择");
        }
        if (timeSet == null) {
            throw new BizException("预约时段选择错误3，请重新选择");
        }
        checkMeetRules(userId, meetId, timeMark);

        AxJoin j = new AxJoin();
        String jid = TimeUtil.makeId();
        j.setId(jid);
        j.setPid(pid());
        j.setJoinId(jid);
        j.setJoinUserId(userId);
        j.setJoinMeetId(meetId);
        j.setJoinMeetTitle(String.valueOf(meet.get("MEET_TITLE")));
        j.setJoinMeetDay(String.valueOf(daySet.get("day")));
        j.setJoinMeetTimeStart(String.valueOf(timeSet.get("start")));
        j.setJoinMeetTimeEnd(String.valueOf(timeSet.get("end")));
        j.setJoinMeetTimeMark(timeMark);
        j.setJoinStartTime(TimeUtil.time2Timestamp(j.getJoinMeetDay() + " " + j.getJoinMeetTimeStart() + ":00"));
        j.setJoinForms(JsonUtil.toJson(forms));
        j.setJoinStatus(JOIN_STATUS_SUCC);
        j.setJoinCode(RandomUtil.randomNumbers(15));
        j.setJoinIsCheckin(0);
        j.setJoinAddTime(TimeUtil.nowMs());
        j.setJoinEditTime(TimeUtil.nowMs());
        joinMapper.insert(j);
        statJoinCnt(meetId, timeMark);
        return Map.of("result", "ok", "joinId", jid);
    }

    public Map<String, Object> viewMeet(String meetPk) {
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetPk)
                .in(AxMeet::getMeetStatus, List.of(MEET_STATUS_COMM, MEET_STATUS_OVER)));
        if (meet == null) {
            return null;
        }
        String today = TimeUtil.timeYmd();
        List<Map<String, Object>> daysSet = getDaysSet(meetPk, today, null);
        List<Map<String, Object>> outDays = new ArrayList<>();
        for (Map<String, Object> dayNode : daysSet) {
            if (((String) dayNode.get("day")).compareTo(today) < 0) {
                continue;
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> times = (List<Map<String, Object>>) dayNode.get("times");
            List<Map<String, Object>> getTimes = new ArrayList<>();
            for (Map<String, Object> timeNode : times) {
                ensureStat(timeNode);
                int st = ((Number) timeNode.getOrDefault("status", 0)).intValue();
                if (st != 1) {
                    continue;
                }
                boolean isLimit = Boolean.TRUE.equals(timeNode.get("isLimit"))
                        || (timeNode.get("isLimit") instanceof Number && ((Number) timeNode.get("isLimit")).intValue() == 1);
                @SuppressWarnings("unchecked")
                Map<String, Object> stat = (Map<String, Object>) timeNode.get("stat");
                int succCnt = ((Number) stat.get("succCnt")).intValue();
                if (isLimit) {
                    int limit = ((Number) timeNode.getOrDefault("limit", 0)).intValue();
                    if (succCnt >= limit) {
                        timeNode.put("error", "预约已满");
                    }
                }
                if (!timeNode.containsKey("error")) {
                    try {
                        Map<String, Object> wrap = new HashMap<>();
                        wrap.put("_id", meetPk);
                        wrap.put("MEET_TITLE", meet.getMeetTitle());
                        wrap.put("MEET_DAYS_SET", List.of(dayNode));
                        checkMeetEndSet(wrap, String.valueOf(timeNode.get("mark")));
                    } catch (BizException ex) {
                        timeNode.put("error", "预约结束");
                    }
                }
                getTimes.add(timeNode);
            }
            dayNode.put("times", getTimes);
            outDays.add(dayNode);
        }
        Map<String, Object> ret = new LinkedHashMap<>();
        ret.put("MEET_DAYS_SET", outDays);
        ret.put("MEET_IS_SHOW_LIMIT", meet.getMeetIsShowLimit());
        ret.put("MEET_TITLE", meet.getMeetTitle());
        ret.put("MEET_CONTENT", JsonUtil.parseList(meet.getMeetContent()));
        return ret;
    }

    public Map<String, Object> detailForJoin(String userId, String meetId, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId)
                .in(AxMeet::getMeetStatus, List.of(MEET_STATUS_COMM, MEET_STATUS_OVER)));
        if (meet == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("MEET_FORM_SET", JsonUtil.parseList(meet.getMeetFormSet()));
        m.put("MEET_TITLE", meet.getMeetTitle());
        Map<String, Object> full = getMeetWithDays(meetId, day);
        Map<String, Object> daySet = getDaySetByTimeMark(full, timeMark);
        Map<String, Object> timeSet = getTimeSetByTimeMark(full, timeMark);
        if (daySet != null && timeSet != null) {
            m.put("dayDesc", TimeUtil.fmtDateChn(String.valueOf(daySet.get("day"))) + " "
                    + timeSet.get("start") + "～" + timeSet.get("end"));
        }

        AxJoin j1 = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinMeetId, meetId)
                .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                .orderByDesc(AxJoin::getJoinAddTime)
                .last("LIMIT 1"));
        AxJoin j2 = j1 == null ? joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinMeetId, meetId)
                .orderByDesc(AxJoin::getJoinAddTime)
                .last("LIMIT 1")) : j1;
        AxJoin j3 = j2 == null ? joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinUserId, userId)
                .orderByDesc(AxJoin::getJoinAddTime)
                .last("LIMIT 1")) : j2;

        List<Map<String, Object>> myForms = j3 != null ? JsonUtil.parseListMap(j3.getJoinForms()) : List.of();
        m.put("myForms", myForms);
        return m;
    }

    public Map<String, Object> userSelfCheckin(String userId, String timeMark) {
        String day = dayFromTimeMark(timeMark);
        String today = TimeUtil.timeYmd();
        if (!day.equals(today)) {
            throw new BizException("仅在预约当天可以签到，当前签到码的日期是" + day);
        }
        long cntSucc = joinMapper.selectCount(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetDay, day)
                .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinStatus, JOIN_STATUS_SUCC));
        long cntCheckin = joinMapper.selectCount(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetDay, day)
                .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinIsCheckin, 1)
                .eq(AxJoin::getJoinStatus, JOIN_STATUS_SUCC));
        String ret;
        if (cntSucc == 0) {
            ret = "您没有本次报名的记录，请在「个人中心」查看详情~";
        } else if (cntSucc == cntCheckin) {
            ret = "您已签到，无须重复签到，请在「个人中心」查看详情~";
        } else {
            List<AxJoin> list = joinMapper.selectList(new LambdaQueryWrapper<AxJoin>()
                    .eq(AxJoin::getPid, pid())
                    .eq(AxJoin::getJoinMeetDay, day)
                    .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                    .eq(AxJoin::getJoinUserId, userId)
                    .eq(AxJoin::getJoinIsCheckin, 0)
                    .eq(AxJoin::getJoinStatus, JOIN_STATUS_SUCC));
            for (AxJoin j : list) {
                j.setJoinIsCheckin(1);
                j.setJoinEditTime(TimeUtil.nowMs());
                joinMapper.updateById(j);
            }
            ret = "签到成功，请在「个人中心」查看详情~";
        }
        return Map.of("ret", ret);
    }

    public void cancelMyJoin(String userId, String joinId) {
        AxJoin join = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getId, joinId)
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinIsCheckin, 0)
                .eq(AxJoin::getJoinStatus, JOIN_STATUS_SUCC));
        if (join == null) {
            throw new BizException("未找到可取消的预约记录");
        }
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, join.getJoinMeetId())
                .in(AxMeet::getMeetStatus, List.of(MEET_STATUS_COMM, MEET_STATUS_OVER)));
        if (meet == null) {
            throw new BizException("预约项目不存在或者已关闭");
        }
        Map<String, Object> full = getMeetWithDays(join.getJoinMeetId(), join.getJoinMeetDay());
        Map<String, Object> timeSet = getTimeSetByTimeMark(full, join.getJoinMeetTimeMark());
        if (timeSet == null) {
            throw new BizException("被取消的时段不存在");
        }
        Map<String, Object> daySet = getDaySetByTimeMark(full, join.getJoinMeetTimeMark());
        long startTime = TimeUtil.time2Timestamp(daySet.get("day") + " " + timeSet.get("start") + ":00");
        if (TimeUtil.nowMs() > startTime) {
            throw new BizException("该预约已经开始，无法取消");
        }
        join.setJoinStatus(JOIN_STATUS_CANCEL);
        join.setJoinReason("");
        join.setJoinIsCheckin(0);
        join.setJoinEditTime(TimeUtil.nowMs());
        joinMapper.updateById(join);
        statJoinCnt(join.getJoinMeetId(), join.getJoinMeetTimeMark());
    }

    public Map<String, Object> getMyJoinDetail(String userId, String joinId) {
        AxJoin j = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getId, joinId)
                .eq(AxJoin::getJoinUserId, userId));
        if (j == null) {
            return null;
        }
        return joinToMap(j);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getMeetListByDayCached(String day) {
        String key = "cache_calendar_index_" + day;
        List<Map<String, Object>> cached = calendarCache.get(key);
        if (cached != null) {
            return cached;
        }
        List<Map<String, Object>> list = getMeetListByDay(day);
        calendarCache.set(key, list);
        return list;
    }

    public List<Map<String, Object>> getMeetListByDay(String day) {
        List<AxMeet> meets = meetMapper.selectList(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getMeetStatus, MEET_STATUS_COMM)
                .orderByAsc(AxMeet::getMeetOrder)
                .orderByDesc(AxMeet::getMeetAddTime));
        List<Map<String, Object>> ret = new ArrayList<>();
        for (AxMeet m : meets) {
            List<Map<String, Object>> useful = getUsefulTimesByDay(m.getId(), day);
            if (useful.isEmpty()) {
                continue;
            }
            Map<String, Object> style = JsonUtil.parseMap(m.getMeetStyleSet());
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("timeDesc", useful.size() > 1 ? useful.size() + "个时段" : String.valueOf(useful.get(0).get("start")));
            node.put("title", m.getMeetTitle());
            node.put("pic", style.get("pic"));
            node.put("_id", m.getId());
            ret.add(node);
        }
        return ret;
    }

    private List<Map<String, Object>> getUsefulTimesByDay(String meetId, String day) {
        AxDay d = dayMapper.selectOne(new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .eq(AxDay::getDayMeetId, meetId)
                .eq(AxDay::getDayStr, day));
        if (d == null) {
            return List.of();
        }
        List<Map<String, Object>> times = JsonUtil.parseListMap(d.getTimesJson());
        return times.stream()
                .filter(t -> ((Number) t.getOrDefault("status", 0)).intValue() == 1)
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    public List<String> getHasDaysFromDayCached(String day) {
        String key = "cache_calendar_has_day_" + day;
        List<String> cached = calendarCache.get(key);
        if (cached != null) {
            return cached;
        }
        List<String> list = getHasDaysFromDay(day);
        calendarCache.set(key, list);
        return list;
    }

    public List<String> getHasDaysFromDay(String fromDay) {
        List<AxDay> rows = dayMapper.selectList(new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .ge(AxDay::getDayStr, fromDay));
        List<String> ret = new ArrayList<>();
        for (AxDay d : rows) {
            List<Map<String, Object>> times = JsonUtil.parseListMap(d.getTimesJson());
            for (Map<String, Object> t : times) {
                if (((Number) t.getOrDefault("status", 0)).intValue() == 1) {
                    ret.add(d.getDayStr());
                    break;
                }
            }
        }
        return ret;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getMeetListUser(Map<String, Object> input) {
        int page = ((Number) input.getOrDefault("page", 1)).intValue();
        int size = input.get("size") == null ? 20 : ((Number) input.get("size")).intValue();
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = input.get("oldTotal") == null ? 0 : ((Number) input.get("oldTotal")).intValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));
        String typeId = input.get("typeId") == null ? null : String.valueOf(input.get("typeId"));
        String sortType = input.get("sortType") == null ? null : String.valueOf(input.get("sortType"));
        String sortVal = input.get("sortVal") == null ? null : String.valueOf(input.get("sortVal"));

        @SuppressWarnings("unchecked")
        Map<String, Object> order = (Map<String, Object>) input.get("orderBy");

        String like = PagingUtil.like(search);
        Map<String, Object> pageResult = PagingUtil.query(meetMapper, () -> {
            QueryWrapper<AxMeet> q = Wrappers.query();
            q.eq("pid", pid())
                    .in("meet_status", List.of(MEET_STATUS_COMM, MEET_STATUS_OVER));
            if (typeId != null && !typeId.isEmpty() && !"0".equals(typeId)) {
                q.eq("meet_type_id", typeId);
            }
            if (like != null) {
                q.like("meet_title", search);
            }
            if ("sort".equals(sortType) && "view".equals(sortVal)) {
                q.orderByDesc("meet_view_cnt", "meet_add_time");
            } else if ("sort".equals(sortType) && "new".equals(sortVal)) {
                q.orderByDesc("meet_add_time");
            } else if (order != null && !order.isEmpty()) {
                for (Map.Entry<String, Object> e : order.entrySet()) {
                    String col = camelMeetField(e.getKey());
                    boolean asc = "asc".equalsIgnoreCase(String.valueOf(e.getValue()));
                    q.orderBy(true, asc, col);
                }
                q.orderByDesc("meet_add_time");
            } else {
                q.orderByAsc("meet_order").orderByDesc("meet_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxMeet> list = (List<AxMeet>) pageResult.get("list");
        List<Map<String, Object>> maps = new ArrayList<>();
        for (AxMeet m : list) {
            Map<String, Object> mm = meetToMap(m);
            mm.put("openRule", leaveDayCount(m.getMeetDays()) + "天可预约");
            maps.add(mm);
        }
        pageResult.put("list", maps);
        return pageResult;
    }

    private int leaveDayCount(String meetDaysJson) {
        List<Object> days = JsonUtil.parseList(meetDaysJson);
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

    private String camelMeetField(String k) {
        return k.replace("MEET_", "meet_").toLowerCase(Locale.ROOT);
    }

    public Map<String, Object> getMyJoinList(String userId, Map<String, Object> input) {
        int page = ((Number) input.getOrDefault("page", 1)).intValue();
        int size = input.get("size") == null ? 20 : ((Number) input.get("size")).intValue();
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = input.get("oldTotal") == null ? 0 : ((Number) input.get("oldTotal")).intValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));
        String sortType = input.get("sortType") == null ? null : String.valueOf(input.get("sortType"));
        String sortVal = input.get("sortVal") == null ? null : String.valueOf(input.get("sortVal"));

        Map<String, Object> pageResult = PagingUtil.query(joinMapper, () -> {
            QueryWrapper<AxJoin> q = Wrappers.query();
            q.eq("pid", pid()).eq("join_user_id", userId);
            if (search != null && !search.isBlank()) {
                q.like("join_meet_title", search);
            }
            if ("timedesc".equals(sortType)) {
                q.orderByDesc("join_meet_day", "join_meet_time_start", "join_add_time");
            } else if ("timeasc".equals(sortType)) {
                q.orderByAsc("join_meet_day", "join_meet_time_start", "join_add_time");
            } else if ("today".equals(sortType)) {
                q.eq("join_meet_day", TimeUtil.timeYmd());
            } else if ("tomorrow".equals(sortType)) {
                q.eq("join_meet_day", TimeUtil.timeYmdPlusSeconds(86400));
            } else if ("succ".equals(sortType)) {
                q.eq("join_status", JOIN_STATUS_SUCC);
            } else if ("cancel".equals(sortType)) {
                q.in("join_status", List.of(JOIN_STATUS_CANCEL, JOIN_STATUS_ADMIN_CANCEL));
            } else {
                q.orderByDesc("join_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxJoin> list = (List<AxJoin>) pageResult.get("list");
        String now = TimeUtil.timeYmdHm();
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxJoin j : list) {
            Map<String, Object> m = joinToMap(j);
            String end = j.getJoinMeetDay() + " " + j.getJoinMeetTimeEnd();
            m.put("isTimeout", now.compareTo(end) > 0 ? 1 : 0);
            m.put("JOIN_MEET_DAY", TimeUtil.fmtDateChn(j.getJoinMeetDay()) + " (" + TimeUtil.week(j.getJoinMeetDay()) + ")");
            m.put("JOIN_ADD_TIME", TimeUtil.timestamp2Time(j.getJoinAddTime(), "Y-M-D h:m"));
            out.add(m);
        }
        pageResult.put("list", out);
        return pageResult;
    }

    public List<Map<String, Object>> getMyJoinSomeday(String userId, String day) {
        List<AxJoin> list = joinMapper.selectList(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinUserId, userId)
                .eq(AxJoin::getJoinMeetDay, day)
                .orderByAsc(AxJoin::getJoinMeetTimeStart)
                .orderByDesc(AxJoin::getJoinAddTime));
        return list.stream().map(this::joinToMap).collect(Collectors.toList());
    }

    private Map<String, Object> meetToMap(AxMeet m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("_id", m.getId());
        map.put("MEET_TITLE", m.getMeetTitle());
        map.put("MEET_STYLE_SET", JsonUtil.parseMap(m.getMeetStyleSet()));
        map.put("MEET_DAYS", JsonUtil.parseList(m.getMeetDays()));
        map.put("MEET_CONTENT", JsonUtil.parseList(m.getMeetContent()));
        map.put("MEET_STATUS", m.getMeetStatus());
        map.put("MEET_TYPE_ID", m.getMeetTypeId());
        map.put("MEET_TYPE_NAME", m.getMeetTypeName());
        map.put("MEET_ORDER", m.getMeetOrder());
        map.put("MEET_IS_SHOW_LIMIT", m.getMeetIsShowLimit());
        map.put("MEET_FORM_SET", JsonUtil.parseList(m.getMeetFormSet()));
        map.put("MEET_ADD_TIME", m.getMeetAddTime());
        map.put("MEET_EDIT_TIME", m.getMeetEditTime());
        return map;
    }

    private Map<String, Object> joinToMap(AxJoin j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", j.getId());
        m.put("JOIN_ID", j.getJoinId());
        m.put("JOIN_IS_CHECKIN", j.getJoinIsCheckin());
        m.put("JOIN_REASON", j.getJoinReason());
        m.put("JOIN_MEET_ID", j.getJoinMeetId());
        m.put("JOIN_MEET_TITLE", j.getJoinMeetTitle());
        m.put("JOIN_MEET_DAY", j.getJoinMeetDay());
        m.put("JOIN_MEET_TIME_START", j.getJoinMeetTimeStart());
        m.put("JOIN_MEET_TIME_END", j.getJoinMeetTimeEnd());
        m.put("JOIN_MEET_TIME_MARK", j.getJoinMeetTimeMark());
        m.put("JOIN_STATUS", j.getJoinStatus());
        m.put("JOIN_ADD_TIME", j.getJoinAddTime());
        m.put("JOIN_CODE", j.getJoinCode());
        m.put("JOIN_FORMS", JsonUtil.parseListMap(j.getJoinForms()));
        return m;
    }
}
