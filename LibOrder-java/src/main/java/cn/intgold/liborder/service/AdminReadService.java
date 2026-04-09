package cn.intgold.liborder.service;

import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.*;
import cn.intgold.liborder.mapper.*;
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
public class AdminReadService {

    private final AxUserMapper userMapper;
    private final AxMeetMapper meetMapper;
    private final AxNewsMapper newsMapper;
    private final AxJoinMapper joinMapper;
    private final AxLogMapper logMapper;
    private final AxMeetTempMapper meetTempMapper;
    private final AxStudyRoomMapper studyRoomMapper;
    private final MeetBizService meetBizService;

    private String pid() {
        return RequestContext.pid();
    }

    public Map<String, Object> adminHome() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userCnt", userMapper.selectCount(new LambdaQueryWrapper<AxUser>().eq(AxUser::getPid, pid())));
        m.put("meetCnt", meetMapper.selectCount(new LambdaQueryWrapper<AxMeet>().eq(AxMeet::getPid, pid())));
        m.put("newsCnt", newsMapper.selectCount(new LambdaQueryWrapper<AxNews>().eq(AxNews::getPid, pid())));
        m.put("joinCnt", joinMapper.selectCount(new LambdaQueryWrapper<AxJoin>().eq(AxJoin::getPid, pid())));
        m.put("studyRoomCnt", studyRoomMapper.selectCount(new LambdaQueryWrapper<AxStudyRoom>().eq(AxStudyRoom::getPid, pid())));
        return m;
    }

    public Map<String, Object> getNewsList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        boolean isTotal = boolVal(input, "isTotal", true);
        int oldTotal = intVal(input, "oldTotal", 0);
        String search = str(input.get("search"));
        String sortType = str(input.get("sortType"));
        String sortVal = str(input.get("sortVal"));

        Map<String, Object> pr = PagingUtil.query(newsMapper, () -> {
            QueryWrapper<AxNews> q = Wrappers.query();
            q.eq("pid", pid());
            if (search != null && !search.isBlank()) {
                q.and(w -> w.like("news_title", search));
            }
            if ("cateId".equals(sortType) && sortVal != null) {
                q.eq("news_cate_id", sortVal);
            } else if ("status".equals(sortType) && sortVal != null) {
                q.eq("news_status", Integer.parseInt(sortVal));
            } else if ("home".equals(sortType) && sortVal != null) {
                q.eq("news_home", Integer.parseInt(sortVal));
            } else if ("sort".equals(sortType) && "view".equals(sortVal)) {
                q.orderByDesc("news_view_cnt", "news_add_time");
            } else if ("sort".equals(sortType) && "new".equals(sortVal)) {
                q.orderByDesc("news_add_time");
            } else {
                q.orderByAsc("news_order").orderByDesc("news_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxNews> rows = (List<AxNews>) pr.get("list");
        pr.put("list", rows.stream().map(this::fullNewsMap).collect(Collectors.toList()));
        return pr;
    }

    public Map<String, Object> getNewsDetail(String id) {
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>().eq(AxNews::getPid, pid()).eq(AxNews::getId, id));
        if (n == null) {
            return null;
        }
        return fullNewsMap(n);
    }

    public Map<String, Object> getMeetList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        boolean isTotal = boolVal(input, "isTotal", true);
        int oldTotal = intVal(input, "oldTotal", 0);
        String search = str(input.get("search"));
        String sortType = str(input.get("sortType"));
        String sortVal = str(input.get("sortVal"));

        Map<String, Object> pr = PagingUtil.query(meetMapper, () -> {
            QueryWrapper<AxMeet> q = Wrappers.query();
            q.eq("pid", pid());
            if (search != null && !search.isBlank()) {
                q.like("meet_title", search);
            }
            if ("status".equals(sortType) && sortVal != null) {
                q.eq("meet_status", Integer.parseInt(sortVal));
            } else if ("typeId".equals(sortType) && sortVal != null) {
                q.eq("meet_type_id", sortVal);
            } else if ("sort".equals(sortType) && "view".equals(sortVal)) {
                q.orderByDesc("meet_view_cnt", "meet_add_time");
            } else {
                q.orderByAsc("meet_order").orderByDesc("meet_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxMeet> rows = (List<AxMeet>) pr.get("list");
        pr.put("list", rows.stream().map(this::meetBizToMap).collect(Collectors.toList()));
        return pr;
    }

    public Map<String, Object> getMeetDetail(String id) {
        AxMeet meet = meetMapper.selectOne(new LambdaQueryWrapper<AxMeet>().eq(AxMeet::getPid, pid()).eq(AxMeet::getId, id));
        if (meet == null) {
            return null;
        }
        Map<String, Object> m = meetBizToMap(meet);
        m.put("MEET_DAYS_SET", meetBizService.getDaysSet(id, TimeUtil.timeYmd(), null));
        return m;
    }

    public List<Map<String, Object>> getDayList(String meetId, String start, String end) {
        return meetBizService.getDaysSet(meetId, start, end);
    }

    public Map<String, Object> getJoinList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        boolean isTotal = boolVal(input, "isTotal", true);
        int oldTotal = intVal(input, "oldTotal", 0);
        String meetId = str(input.get("meetId"));
        String mark = str(input.get("mark"));
        String search = str(input.get("search"));
        String sortType = str(input.get("sortType"));
        String sortVal = str(input.get("sortVal"));

        Map<String, Object> pr = PagingUtil.query(joinMapper, () -> {
            QueryWrapper<AxJoin> q = Wrappers.query();
            q.eq("pid", pid()).eq("join_meet_id", meetId).eq("join_meet_time_mark", mark);
            if (search != null && !search.isBlank()) {
                String esc = search.replace("%", "\\%").replace("_", "\\_");
                q.apply("CAST(join_forms AS CHAR) LIKE {0}", "%" + esc + "%");
            }
            if ("status".equals(sortType) && sortVal != null) {
                int sv = Integer.parseInt(sortVal);
                if (sv == 1099) {
                    q.in("join_status", List.of(10, 99));
                } else {
                    q.eq("join_status", sv);
                }
            } else if ("checkin".equals(sortType) && sortVal != null) {
                q.eq("join_status", MeetBizService.JOIN_STATUS_SUCC);
                q.eq("join_is_checkin", "1".equals(sortVal) ? 1 : 0);
            }
            q.orderByDesc("join_edit_time");
            return q;
        }, page, size, isTotal, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxJoin> rows = (List<AxJoin>) pr.get("list");
        pr.put("list", rows.stream().map(this::joinToMap).collect(Collectors.toList()));
        return pr;
    }

    public Map<String, Object> getUserList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        boolean isTotal = boolVal(input, "isTotal", true);
        int oldTotal = intVal(input, "oldTotal", 0);
        String search = str(input.get("search"));
        String sortType = str(input.get("sortType"));
        String sortVal = str(input.get("sortVal"));

        Map<String, Object> pageResult = PagingUtil.query(userMapper, () -> {
            QueryWrapper<AxUser> q = Wrappers.query();
            q.eq("pid", pid());
            if (search != null && !search.isBlank()) {
                q.and(w -> w.like("user_name", search).or().like("user_mobile", search));
            }
            if ("status".equals(sortType) && sortVal != null) {
                q.eq("user_status", Integer.parseInt(sortVal));
            } else if ("sort".equals(sortType) && "newdesc".equals(sortVal)) {
                q.orderByDesc("user_add_time");
            } else if ("sort".equals(sortType) && "newasc".equals(sortVal)) {
                q.orderByAsc("user_add_time");
            } else {
                q.orderByDesc("user_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxUser> list = (List<AxUser>) pageResult.get("list");
        List<Map<String, Object>> maps = list.stream().map(this::userToMap).collect(Collectors.toList());
        pageResult.put("list", maps);
        return pageResult;
    }

    public Map<String, Object> getUserDetail(String idOrOpenId) {
        AxUser u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid())
                .eq(AxUser::getId, idOrOpenId));
        if (u == null) {
            u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                    .eq(AxUser::getPid, pid())
                    .eq(AxUser::getUserMiniOpenid, idOrOpenId));
        }
        if (u == null) {
            return null;
        }
        Map<String, Object> m = userToMap(u);
        m.put("USER_ADD_TIME", TimeUtil.timestamp2Time(u.getUserAddTime(), "Y-M-D h:m"));
        m.put("USER_LOGIN_TIME", u.getUserLoginTime() == null || u.getUserLoginTime() == 0
                ? "未登录"
                : TimeUtil.timestamp2Time(u.getUserLoginTime(), "Y-M-D h:m"));
        return m;
    }

    public Map<String, Object> getLogList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        int oldTotal = intVal(input, "oldTotal", 0);
        String search = str(input.get("search"));
        String sortType = str(input.get("sortType"));
        String sortVal = str(input.get("sortVal"));

        Map<String, Object> pr = PagingUtil.query(logMapper, () -> {
            QueryWrapper<AxLog> q = Wrappers.query();
            q.eq("pid", pid());
            if (search != null && !search.isBlank()) {
                q.and(w -> w.like("log_content", search).or().like("log_admin_name", search));
            }
            if ("type".equals(sortType) && sortVal != null) {
                q.eq("log_type", Integer.parseInt(sortVal));
            }
            q.orderByDesc("log_add_time");
            return q;
        }, page, size, true, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxLog> rows = (List<AxLog>) pr.get("list");
        pr.put("list", rows.stream().map(this::logToMap).collect(Collectors.toList()));
        return pr;
    }

    public Map<String, Object> getTempList(Map<String, Object> input) {
        int page = intVal(input, "page", 1);
        int size = intVal(input, "size", 20);
        boolean isTotal = boolVal(input, "isTotal", true);
        int oldTotal = intVal(input, "oldTotal", 0);
        Map<String, Object> pr = PagingUtil.query(meetTempMapper, () -> {
            QueryWrapper<AxMeetTemp> q = Wrappers.query();
            q.eq("pid", pid());
            q.orderByDesc("temp_add_time");
            return q;
        }, page, size, isTotal, oldTotal);
        @SuppressWarnings("unchecked")
        List<AxMeetTemp> rows = (List<AxMeetTemp>) pr.get("list");
        pr.put("list", rows.stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("_id", t.getId());
            m.put("TEMP_NAME", t.getTempName());
            m.put("TEMP_TIMES", JsonUtil.parseListMap(t.getTempTimes()));
            return m;
        }).collect(Collectors.toList()));
        return pr;
    }

    public String genMiniQrStub() {
        return "";
    }

    private Map<String, Object> userToMap(AxUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", u.getId());
        m.put("USER_ID", u.getUserId());
        m.put("USER_MINI_OPENID", u.getUserMiniOpenid());
        m.put("USER_NAME", u.getUserName());
        m.put("USER_MOBILE", u.getUserMobile());
        m.put("USER_STATUS", u.getUserStatus());
        m.put("USER_CITY", u.getUserCity() != null ? u.getUserCity() : "");
        m.put("USER_TRADE", u.getUserTrade() != null ? u.getUserTrade() : "");
        m.put("USER_WORK", u.getUserWork() != null ? u.getUserWork() : "");
        m.put("USER_LOGIN_CNT", u.getUserLoginCnt());
        m.put("USER_ADD_TIME", TimeUtil.timestamp2Time(u.getUserAddTime(), "Y-M-D h:m"));
        return m;
    }

    private Map<String, Object> fullNewsMap(AxNews n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", n.getId());
        m.put("NEWS_TITLE", n.getNewsTitle());
        m.put("NEWS_DESC", n.getNewsDesc());
        m.put("NEWS_CONTENT", JsonUtil.parseList(n.getNewsContent()));
        m.put("NEWS_PIC", JsonUtil.parseList(n.getNewsPic()));
        m.put("NEWS_CATE_ID", n.getNewsCateId());
        m.put("NEWS_CATE_NAME", n.getNewsCateName());
        m.put("NEWS_ADD_TIME", n.getNewsAddTime());
        m.put("NEWS_EDIT_TIME", n.getNewsEditTime());
        m.put("NEWS_STATUS", n.getNewsStatus());
        m.put("NEWS_TYPE", n.getNewsType());
        m.put("NEWS_URL", n.getNewsUrl());
        m.put("NEWS_ORDER", n.getNewsOrder());
        m.put("NEWS_HOME", n.getNewsHome());
        m.put("NEWS_VIEW_CNT", n.getNewsViewCnt());
        return m;
    }

    private Map<String, Object> joinToMap(AxJoin j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", j.getId());
        m.put("JOIN_ID", j.getJoinId());
        m.put("JOIN_IS_CHECKIN", j.getJoinIsCheckin());
        m.put("JOIN_CODE", j.getJoinCode());
        m.put("JOIN_USER_ID", j.getJoinUserId());
        m.put("JOIN_MEET_ID", j.getJoinMeetId());
        m.put("JOIN_MEET_TITLE", j.getJoinMeetTitle());
        m.put("JOIN_MEET_DAY", j.getJoinMeetDay());
        m.put("JOIN_MEET_TIME_START", j.getJoinMeetTimeStart());
        m.put("JOIN_MEET_TIME_END", j.getJoinMeetTimeEnd());
        m.put("JOIN_MEET_TIME_MARK", j.getJoinMeetTimeMark());
        m.put("JOIN_FORMS", JsonUtil.parseListMap(j.getJoinForms()));
        m.put("JOIN_STATUS", j.getJoinStatus());
        m.put("JOIN_REASON", j.getJoinReason());
        m.put("JOIN_EDIT_TIME", j.getJoinEditTime());
        return m;
    }

    private Map<String, Object> logToMap(AxLog log) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", log.getId());
        m.put("LOG_CONTENT", log.getLogContent());
        m.put("LOG_ADMIN_ID", log.getLogAdminId());
        m.put("LOG_ADMIN_NAME", log.getLogAdminName());
        m.put("LOG_TYPE", log.getLogType());
        m.put("LOG_ADD_TIME", log.getLogAddTime());
        return m;
    }

    private Map<String, Object> meetBizToMap(AxMeet m) {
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

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static int intVal(Map<String, Object> p, String k, int def) {
        Object v = p.get(k);
        if (v == null) {
            return def;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return Integer.parseInt(String.valueOf(v));
    }

    private static boolean boolVal(Map<String, Object> p, String k, boolean def) {
        Object v = p.get(k);
        if (v == null) {
            return def;
        }
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return Boolean.parseBoolean(String.valueOf(v));
    }
}
