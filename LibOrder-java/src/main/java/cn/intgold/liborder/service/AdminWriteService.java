package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminWriteService {

    private final AxMeetMapper meetMapper;
    private final AxDayMapper dayMapper;
    private final AxJoinMapper joinMapper;
    private final AxNewsMapper newsMapper;
    private final AxUserMapper userMapper;
    private final AxSetupMapper setupMapper;
    private final AxMeetTempMapper meetTempMapper;
    private final MeetBizService meetBizService;
    private final CalendarCache calendarCache;
    private final AppProperties appProperties;

    private String pid() {
        return RequestContext.pid();
    }

    // ---------- helpers ----------
    private static String mustStr(Map<String, Object> p, String key) {
        Object v = p == null ? null : p.get(key);
        if (v == null || String.valueOf(v).isBlank()) {
            throw new BizException("缺少参数: " + key, ErrorCodes.DATA);
        }
        return String.valueOf(v);
    }

    private static String optStr(Map<String, Object> p, String key, String def) {
        Object v = p == null ? null : p.get(key);
        if (v == null) {
            return def;
        }
        String s = String.valueOf(v);
        return s.isBlank() ? def : s;
    }

    private static int optInt(Map<String, Object> p, String key, int def) {
        Object v = p == null ? null : p.get(key);
        if (v == null) {
            return def;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return Integer.parseInt(String.valueOf(v));
    }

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

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeTimes(Object timesObj) {
        if (!(timesObj instanceof List<?> raw)) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : raw) {
            if (o instanceof Map) {
                Map<String, Object> t = new LinkedHashMap<>((Map<String, Object>) o);
                ensureStat(t);
                out.add(t);
            }
        }
        return out;
    }

    private List<String> extractMeetDayKeys(List<Map<String, Object>> daysSet) {
        List<String> keys = new ArrayList<>();
        for (Map<String, Object> n : daysSet) {
            keys.add(String.valueOf(n.get("day")));
        }
        Collections.sort(keys);
        return keys;
    }

    private void saveDaysForMeet(String meetId, List<Map<String, Object>> daysSet) {
        dayMapper.delete(new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .eq(AxDay::getDayMeetId, meetId));
        for (Map<String, Object> dayNode : daysSet) {
            String dayStr = String.valueOf(dayNode.get("day"));
            String dayDesc = dayNode.get("dayDesc") == null ? "" : String.valueOf(dayNode.get("dayDesc"));
            List<Map<String, Object>> times = normalizeTimes(dayNode.get("times"));
            AxDay d = new AxDay();
            String did = TimeUtil.makeId();
            d.setId(did);
            d.setPid(pid());
            d.setDayId(did);
            d.setDayMeetId(meetId);
            d.setDayStr(dayStr);
            d.setDayDesc(dayDesc);
            d.setTimesJson(JsonUtil.toJson(times));
            d.setDayAddTime(TimeUtil.nowMs());
            d.setDayEditTime(TimeUtil.nowMs());
            dayMapper.insert(d);
        }
    }

    private void refreshJoinStats(String meetId) {
        List<AxJoin> joins = joinMapper.selectList(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId));
        Set<String> marks = new LinkedHashSet<>();
        for (AxJoin j : joins) {
            marks.add(j.getJoinMeetTimeMark());
        }
        for (String m : marks) {
            meetBizService.statJoinCnt(meetId, m);
        }
    }

    public Map<String, Object> insertMeet(AxAdmin admin, Map<String, Object> p) {
        String title = mustStr(p, "title");
        String typeId = mustStr(p, "typeId");
        String typeName = mustStr(p, "typeName");
        int order = optInt(p, "order", 9999);
        int isShowLimit = optInt(p, "isShowLimit", 1);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> daysSet = (List<Map<String, Object>>) p.get("daysSet");
        if (daysSet == null || daysSet.isEmpty()) {
            throw new BizException("缺少预约时间设置", ErrorCodes.DATA);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> formSet = (List<Map<String, Object>>) p.get("formSet");
        if (formSet == null) {
            throw new BizException("缺少用户资料设置", ErrorCodes.DATA);
        }
        String id = TimeUtil.makeId();
        long now = TimeUtil.nowMs();
        AxMeet m = new AxMeet();
        m.setId(id);
        m.setPid(pid());
        m.setMeetId(id);
        m.setMeetAdminId(admin.getAdminId());
        m.setMeetTitle(title);
        m.setMeetTypeId(typeId);
        m.setMeetTypeName(typeName);
        m.setMeetOrder(order);
        m.setMeetIsShowLimit(isShowLimit);
        m.setMeetStatus(MeetBizService.MEET_STATUS_COMM);
        m.setMeetContent(JsonUtil.toJson(List.of()));
        m.setMeetStyleSet(JsonUtil.toJson(new LinkedHashMap<>()));
        m.setMeetFormSet(JsonUtil.toJson(formSet));
        m.setMeetDays(JsonUtil.toJson(extractMeetDayKeys(daysSet)));
        m.setMeetViewCnt(0);
        m.setMeetAddTime(now);
        m.setMeetEditTime(now);
        meetMapper.insert(m);
        saveDaysForMeet(id, daysSet);
        calendarCache.clearAll();
        return Map.of("id", id);
    }

    public void editMeet(AxAdmin admin, Map<String, Object> p) {
        String id = mustStr(p, "id");
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, id));
        if (meet == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        String title = mustStr(p, "title");
        String typeId = mustStr(p, "typeId");
        String typeName = mustStr(p, "typeName");
        int order = optInt(p, "order", 9999);
        int isShowLimit = optInt(p, "isShowLimit", 1);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> daysSet = (List<Map<String, Object>>) p.get("daysSet");
        if (daysSet == null || daysSet.isEmpty()) {
            throw new BizException("缺少预约时间设置", ErrorCodes.DATA);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> formSet = (List<Map<String, Object>>) p.get("formSet");
        if (formSet == null) {
            throw new BizException("缺少用户资料设置", ErrorCodes.DATA);
        }
        meet.setMeetTitle(title);
        meet.setMeetTypeId(typeId);
        meet.setMeetTypeName(typeName);
        meet.setMeetOrder(order);
        meet.setMeetIsShowLimit(isShowLimit);
        meet.setMeetFormSet(JsonUtil.toJson(formSet));
        meet.setMeetDays(JsonUtil.toJson(extractMeetDayKeys(daysSet)));
        meet.setMeetEditTime(TimeUtil.nowMs());
        meetMapper.updateById(meet);
        saveDaysForMeet(id, daysSet);
        refreshJoinStats(id);
        calendarCache.clearAll();
    }

    public void delMeet(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId));
        if (meet == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        joinMapper.delete(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId));
        dayMapper.delete(new LambdaQueryWrapper<AxDay>()
                .eq(AxDay::getPid, pid())
                .eq(AxDay::getDayMeetId, meetId));
        meetMapper.deleteById(meetId);
        calendarCache.clearAll();
    }

    public void updateMeetContent(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        Object content = p.get("content");
        AxMeet m = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId));
        if (m == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        m.setMeetContent(JsonUtil.toJson(content == null ? List.of() : content));
        m.setMeetEditTime(TimeUtil.nowMs());
        meetMapper.updateById(m);
        calendarCache.clearAll();
    }

    public void updateMeetStyleSet(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        Object styleSet = p.get("styleSet");
        AxMeet m = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId));
        if (m == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        m.setMeetStyleSet(JsonUtil.toJson(styleSet == null ? new LinkedHashMap<>() : styleSet));
        m.setMeetEditTime(TimeUtil.nowMs());
        meetMapper.updateById(m);
        calendarCache.clearAll();
    }

    public void sortMeet(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        int sort = optInt(p, "sort", 9999);
        AxMeet m = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId));
        if (m == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        m.setMeetOrder(sort);
        m.setMeetEditTime(TimeUtil.nowMs());
        meetMapper.updateById(m);
        calendarCache.clearAll();
    }

    public void statusMeet(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        int status = optInt(p, "status", 1);
        AxMeet m = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>()
                .eq(AxMeet::getPid, pid())
                .eq(AxMeet::getId, meetId));
        if (m == null) {
            throw new BizException("预约不存在", ErrorCodes.DATA);
        }
        m.setMeetStatus(status);
        m.setMeetEditTime(TimeUtil.nowMs());
        meetMapper.updateById(m);
        calendarCache.clearAll();
    }

    public void cancelJoinByTimeMark(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        String timeMark = mustStr(p, "timeMark");
        String reason = optStr(p, "reason", "后台取消该时段全部预约");
        List<AxJoin> list = joinMapper.selectList(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId)
                .eq(AxJoin::getJoinMeetTimeMark, timeMark)
                .eq(AxJoin::getJoinStatus, MeetBizService.JOIN_STATUS_SUCC));
        for (AxJoin j : list) {
            j.setJoinStatus(MeetBizService.JOIN_STATUS_ADMIN_CANCEL);
            j.setJoinReason(reason);
            j.setJoinEditTime(TimeUtil.nowMs());
            joinMapper.updateById(j);
        }
        meetBizService.statJoinCnt(meetId, timeMark);
        calendarCache.clearAll();
    }

    public void statusJoin(AxAdmin admin, Map<String, Object> p) {
        String joinId = mustStr(p, "joinId");
        int status = optInt(p, "status", MeetBizService.JOIN_STATUS_SUCC);
        String reason = optStr(p, "reason", "");
        AxJoin j = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getId, joinId));
        if (j == null) {
            throw new BizException("报名记录不存在", ErrorCodes.DATA);
        }
        int old = j.getJoinStatus() == null ? 0 : j.getJoinStatus();
        j.setJoinStatus(status);
        j.setJoinReason(reason);
        j.setJoinEditAdminId(admin.getAdminId());
        j.setJoinEditAdminName(admin.getAdminName());
        j.setJoinEditAdminTime(TimeUtil.nowMs());
        j.setJoinEditTime(TimeUtil.nowMs());
        joinMapper.updateById(j);
        if (old == MeetBizService.JOIN_STATUS_SUCC || status == MeetBizService.JOIN_STATUS_SUCC) {
            meetBizService.statJoinCnt(j.getJoinMeetId(), j.getJoinMeetTimeMark());
        }
        calendarCache.clearAll();
    }

    public void delJoin(Map<String, Object> p) {
        String joinId = mustStr(p, "joinId");
        AxJoin j = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getId, joinId));
        if (j == null) {
            throw new BizException("报名记录不存在", ErrorCodes.DATA);
        }
        String meetId = j.getJoinMeetId();
        String mark = j.getJoinMeetTimeMark();
        boolean wasSucc = j.getJoinStatus() != null && j.getJoinStatus() == MeetBizService.JOIN_STATUS_SUCC;
        joinMapper.deleteById(joinId);
        if (wasSucc) {
            meetBizService.statJoinCnt(meetId, mark);
        }
        calendarCache.clearAll();
    }

    public void checkinJoin(Map<String, Object> p) {
        String joinId = mustStr(p, "joinId");
        int flag = optInt(p, "flag", 1);
        AxJoin j = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getId, joinId));
        if (j == null) {
            throw new BizException("报名记录不存在", ErrorCodes.DATA);
        }
        j.setJoinIsCheckin(flag);
        j.setJoinEditTime(TimeUtil.nowMs());
        joinMapper.updateById(j);
    }

    public void scanJoin(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        String code = mustStr(p, "code");
        AxJoin j = joinMapper.selectOne(new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId)
                .eq(AxJoin::getJoinCode, code)
                .eq(AxJoin::getJoinStatus, MeetBizService.JOIN_STATUS_SUCC)
                .last("LIMIT 1"));
        if (j == null) {
            throw new BizException("未找到有效报名记录", ErrorCodes.DATA);
        }
        j.setJoinIsCheckin(1);
        j.setJoinEditTime(TimeUtil.nowMs());
        joinMapper.updateById(j);
    }

    public String genSelfCheckinQr(Map<String, Object> p) {
        mustStr(p, "page");
        mustStr(p, "timeMark");
        return "";
    }

    // ---------- news ----------
    public Map<String, Object> insertNews(AxAdmin admin, Map<String, Object> p) {
        String title = mustStr(p, "title");
        String cateId = mustStr(p, "cateId");
        String cateName = mustStr(p, "cateName");
        int order = optInt(p, "order", 9999);
        int type = optInt(p, "type", 0);
        String desc = optStr(p, "desc", "");
        String url = optStr(p, "url", "");
        if (type == 1 && url.isBlank()) {
            throw new BizException("外部链接不能为空", ErrorCodes.DATA);
        }
        String id = TimeUtil.makeId();
        long now = TimeUtil.nowMs();
        AxNews n = new AxNews();
        n.setId(id);
        n.setPid(pid());
        n.setNewsId(id);
        n.setNewsAdminId(admin.getAdminId());
        n.setNewsTitle(title);
        n.setNewsDesc(desc);
        n.setNewsUrl(url);
        n.setNewsType(type);
        n.setNewsCateId(cateId);
        n.setNewsCateName(cateName);
        n.setNewsOrder(order);
        n.setNewsHome(9999);
        n.setNewsStatus(1);
        n.setNewsContent(JsonUtil.toJson(List.of()));
        n.setNewsPic(JsonUtil.toJson(List.of()));
        n.setNewsAddTime(now);
        n.setNewsEditTime(now);
        newsMapper.insert(n);
        return Map.of("id", id);
    }

    public void editNews(Map<String, Object> p) {
        String id = mustStr(p, "id");
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, id));
        if (n == null) {
            throw new BizException("资讯不存在", ErrorCodes.DATA);
        }
        n.setNewsTitle(mustStr(p, "title"));
        n.setNewsCateId(mustStr(p, "cateId"));
        n.setNewsCateName(mustStr(p, "cateName"));
        n.setNewsOrder(optInt(p, "order", n.getNewsOrder()));
        n.setNewsType(optInt(p, "type", n.getNewsType()));
        if (p.containsKey("desc")) {
            n.setNewsDesc(optStr(p, "desc", ""));
        }
        if (p.containsKey("url")) {
            n.setNewsUrl(optStr(p, "url", ""));
        }
        n.setNewsEditTime(TimeUtil.nowMs());
        newsMapper.updateById(n);
    }

    public void delNews(Map<String, Object> p) {
        String id = mustStr(p, "id");
        newsMapper.delete(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, id));
    }

    public void updateNewsContent(Map<String, Object> p) {
        String newsId = mustStr(p, "newsId");
        Object content = p.get("content");
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, newsId));
        if (n == null) {
            throw new BizException("资讯不存在", ErrorCodes.DATA);
        }
        n.setNewsContent(JsonUtil.toJson(content == null ? List.of() : content));
        n.setNewsEditTime(TimeUtil.nowMs());
        newsMapper.updateById(n);
    }

    @SuppressWarnings("unchecked")
    public void updateNewsPic(Map<String, Object> p) {
        String newsId = mustStr(p, "newsId");
        Object imgList = p.get("imgList");
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, newsId));
        if (n == null) {
            throw new BizException("资讯不存在", ErrorCodes.DATA);
        }
        n.setNewsPic(JsonUtil.toJson(imgList == null ? List.of() : imgList));
        n.setNewsEditTime(TimeUtil.nowMs());
        newsMapper.updateById(n);
    }

    public void sortNews(Map<String, Object> p) {
        String id = mustStr(p, "id");
        int sort = optInt(p, "sort", 9999);
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, id));
        if (n == null) {
            throw new BizException("资讯不存在", ErrorCodes.DATA);
        }
        n.setNewsOrder(sort);
        n.setNewsEditTime(TimeUtil.nowMs());
        newsMapper.updateById(n);
    }

    public void statusNews(Map<String, Object> p) {
        String id = mustStr(p, "id");
        int status = optInt(p, "status", 1);
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, id));
        if (n == null) {
            throw new BizException("资讯不存在", ErrorCodes.DATA);
        }
        n.setNewsStatus(status);
        n.setNewsEditTime(TimeUtil.nowMs());
        newsMapper.updateById(n);
    }

    // ---------- setup ----------
    @SuppressWarnings("unchecked")
    public void setupAbout(Map<String, Object> p) {
        String about = mustStr(p, "about");
        Object aboutPic = p.get("aboutPic");
        AxSetup s = setupOrCreate();
        s.setSetupAbout(about);
        s.setSetupAboutPic(JsonUtil.toJson(aboutPic == null ? List.of() : aboutPic));
        s.setSetupEditTime(TimeUtil.nowMs());
        setupMapper.updateById(s);
    }

    public void setupContact(Map<String, Object> p) {
        AxSetup s = setupOrCreate();
        if (p.containsKey("phone")) {
            Object ph = p.get("phone");
            s.setSetupPhone(ph == null || String.valueOf(ph).isBlank() ? null : String.valueOf(ph));
        }
        if (p.containsKey("address")) {
            Object ad = p.get("address");
            s.setSetupAddress(ad == null || String.valueOf(ad).isBlank() ? null : String.valueOf(ad));
        }
        if (p.containsKey("servicePic")) {
            s.setSetupServicePic(JsonUtil.toJson(p.get("servicePic")));
        }
        if (p.containsKey("officePic")) {
            s.setSetupOfficePic(JsonUtil.toJson(p.get("officePic")));
        }
        s.setSetupEditTime(TimeUtil.nowMs());
        setupMapper.updateById(s);
    }

    private AxSetup setupOrCreate() {
        AxSetup s = setupMapper.selectOne(new LambdaQueryWrapper<AxSetup>().eq(AxSetup::getPid, pid()));
        if (s != null) {
            return s;
        }
        String id = TimeUtil.makeId();
        s = new AxSetup();
        s.setId(id);
        s.setPid(pid());
        s.setSetupId(id);
        s.setSetupAbout("");
        s.setSetupAddTime(TimeUtil.nowMs());
        s.setSetupEditTime(TimeUtil.nowMs());
        setupMapper.insert(s);
        return s;
    }

    // ---------- user ----------
    public void delUser(Map<String, Object> p) {
        String id = mustStr(p, "id");
        userMapper.delete(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid())
                .eq(AxUser::getId, id));
    }

    // ---------- temp ----------
    public Map<String, Object> insertTemp(Map<String, Object> p) {
        String name = mustStr(p, "name");
        Object times = p.get("times");
        String id = TimeUtil.makeId();
        long now = TimeUtil.nowMs();
        AxMeetTemp t = new AxMeetTemp();
        t.setId(id);
        t.setPid(pid());
        t.setTempName(name);
        t.setTempTimes(JsonUtil.toJson(times == null ? List.of() : times));
        t.setTempAddTime(now);
        t.setTempEditTime(now);
        meetTempMapper.insert(t);
        return Map.of("id", id);
    }

    public void editTemp(Map<String, Object> p) {
        String id = mustStr(p, "id");
        int limit = optInt(p, "limit", 0);
        boolean isLimit = false;
        Object il = p.get("isLimit");
        if (il instanceof Boolean b) {
            isLimit = b;
        } else if (il != null) {
            isLimit = "1".equals(String.valueOf(il)) || Boolean.parseBoolean(String.valueOf(il));
        }
        AxMeetTemp t = meetTempMapper.selectOne(new LambdaQueryWrapper<AxMeetTemp>()
                .eq(AxMeetTemp::getPid, pid())
                .eq(AxMeetTemp::getId, id));
        if (t == null) {
            throw new BizException("模板不存在", ErrorCodes.DATA);
        }
        List<Map<String, Object>> arr = JsonUtil.parseListMap(t.getTempTimes());
        for (Map<String, Object> node : arr) {
            node.put("isLimit", isLimit);
            node.put("limit", limit);
        }
        t.setTempTimes(JsonUtil.toJson(arr));
        t.setTempEditTime(TimeUtil.nowMs());
        meetTempMapper.updateById(t);
    }

    public void delTemp(Map<String, Object> p) {
        String id = mustStr(p, "id");
        meetTempMapper.delete(new LambdaQueryWrapper<AxMeetTemp>()
                .eq(AxMeetTemp::getPid, pid())
                .eq(AxMeetTemp::getId, id));
    }

    // ---------- export ----------
    private Path exportDir() throws IOException {
        Path d = Path.of(appProperties.getFileUploadDir()).resolve("export").toAbsolutePath().normalize();
        Files.createDirectories(d);
        return d;
    }

    private String publicFileUrl(String relativeUnderUploads) {
        return appProperties.getPublicBaseUrl().replaceAll("/$", "") + "/uploads/" + relativeUnderUploads;
    }

    public Map<String, Object> joinDataGet(Map<String, Object> p) {
        try {
            if (optInt(p, "isDel", 0) == 1) {
                Files.deleteIfExists(exportDir().resolve("join_export.csv"));
            }
            Path f = exportDir().resolve("join_export.csv");
            if (!Files.exists(f)) {
                return Map.of("url", "", "time", "");
            }
            long lm = Files.getLastModifiedTime(f).toMillis();
            String time = TimeUtil.timestamp2Time(lm, "Y-M-D h:m");
            return Map.of("url", publicFileUrl("export/join_export.csv"), "time", time);
        } catch (IOException e) {
            throw new BizException("读取导出文件失败", ErrorCodes.SVR);
        }
    }

    public Map<String, Object> joinDataExport(Map<String, Object> p) {
        String meetId = mustStr(p, "meetId");
        String startDay = mustStr(p, "startDay");
        String endDay = mustStr(p, "endDay");
        int status = optInt(p, "status", 1);
        LambdaQueryWrapper<AxJoin> w = new LambdaQueryWrapper<AxJoin>()
                .eq(AxJoin::getPid, pid())
                .eq(AxJoin::getJoinMeetId, meetId)
                .between(AxJoin::getJoinMeetDay, startDay, endDay);
        if (status == 1) {
            w.eq(AxJoin::getJoinStatus, MeetBizService.JOIN_STATUS_SUCC);
        }
        List<AxJoin> rows = joinMapper.selectList(w);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("day,timeMark,status,checkin,code,userId,title,forms\n");
        for (AxJoin j : rows) {
            sb.append(csv(j.getJoinMeetDay()))
                    .append(',')
                    .append(csv(j.getJoinMeetTimeMark()))
                    .append(',')
                    .append(j.getJoinStatus())
                    .append(',')
                    .append(j.getJoinIsCheckin())
                    .append(',')
                    .append(csv(j.getJoinCode()))
                    .append(',')
                    .append(csv(j.getJoinUserId()))
                    .append(',')
                    .append(csv(j.getJoinMeetTitle()))
                    .append(',')
                    .append(csv(j.getJoinForms()))
                    .append('\n');
        }
        try {
            Path f = exportDir().resolve("join_export.csv");
            Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
            long lm = Files.getLastModifiedTime(f).toMillis();
            return Map.of(
                    "total", rows.size(),
                    "url", publicFileUrl("export/join_export.csv"),
                    "time", TimeUtil.timestamp2Time(lm, "Y-M-D h:m"));
        } catch (IOException e) {
            throw new BizException("写出导出文件失败", ErrorCodes.SVR);
        }
    }

    public void joinDataDel() {
        try {
            Files.deleteIfExists(exportDir().resolve("join_export.csv"));
        } catch (IOException e) {
            throw new BizException("删除导出文件失败", ErrorCodes.SVR);
        }
    }

    public Map<String, Object> userDataGet(Map<String, Object> p) {
        try {
            if (optInt(p, "isDel", 0) == 1) {
                Files.deleteIfExists(exportDir().resolve("user_export.csv"));
            }
            Path f = exportDir().resolve("user_export.csv");
            if (!Files.exists(f)) {
                return Map.of("url", "", "time", "");
            }
            long lm = Files.getLastModifiedTime(f).toMillis();
            return Map.of("url", publicFileUrl("export/user_export.csv"), "time", TimeUtil.timestamp2Time(lm, "Y-M-D h:m"));
        } catch (IOException e) {
            throw new BizException("读取导出文件失败", ErrorCodes.SVR);
        }
    }

    public Map<String, Object> userDataExport(Map<String, Object> p) {
        List<AxUser> rows = userMapper.selectList(new LambdaQueryWrapper<AxUser>().eq(AxUser::getPid, pid()));
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("id,openid,name,mobile,status,loginCnt,addTime\n");
        for (AxUser u : rows) {
            sb.append(csv(u.getId()))
                    .append(',')
                    .append(csv(u.getUserMiniOpenid()))
                    .append(',')
                    .append(csv(u.getUserName()))
                    .append(',')
                    .append(csv(u.getUserMobile()))
                    .append(',')
                    .append(u.getUserStatus())
                    .append(',')
                    .append(u.getUserLoginCnt() == null ? 0 : u.getUserLoginCnt())
                    .append(',')
                    .append(u.getUserAddTime() == null ? "" : TimeUtil.timestamp2Time(u.getUserAddTime(), "Y-M-D h:m"))
                    .append('\n');
        }
        try {
            Path f = exportDir().resolve("user_export.csv");
            Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
            long lm = Files.getLastModifiedTime(f).toMillis();
            return Map.of(
                    "total", rows.size(),
                    "url", publicFileUrl("export/user_export.csv"),
                    "time", TimeUtil.timestamp2Time(lm, "Y-M-D h:m"));
        } catch (IOException e) {
            throw new BizException("写出导出文件失败", ErrorCodes.SVR);
        }
    }

    public void userDataDel() {
        try {
            Files.deleteIfExists(exportDir().resolve("user_export.csv"));
        } catch (IOException e) {
            throw new BizException("删除导出文件失败", ErrorCodes.SVR);
        }
    }

    private static String csv(String s) {
        if (s == null) {
            return "\"\"";
        }
        String x = s.replace("\"", "\"\"");
        return '"' + x + '"';
    }
}
