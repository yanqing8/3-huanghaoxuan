package cn.intgold.liborder.service;

import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxNews;
import cn.intgold.liborder.mapper.AxNewsMapper;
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
public class NewsApiService {

    private final AxNewsMapper newsMapper;

    private String pid() {
        return RequestContext.pid();
    }

    public List<Map<String, Object>> getHomeNewsList() {
        List<AxNews> list = newsMapper.selectList(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getNewsStatus, 1)
                .orderByAsc(AxNews::getNewsHome)
                .orderByAsc(AxNews::getNewsOrder)
                .orderByDesc(AxNews::getNewsAddTime)
                .last("LIMIT 10"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxNews n : list) {
            Map<String, Object> m = newsToMap(n);
            m.put("NEWS_ADD_TIME", TimeUtil.timestamp2Time(n.getNewsAddTime(), "Y-M-D"));
            out.add(transNewsItem(m));
        }
        return out;
    }

    public Map<String, Object> getNewsList(Map<String, Object> input) {
        int page = ((Number) input.getOrDefault("page", 1)).intValue();
        int size = input.get("size") == null ? 20 : ((Number) input.get("size")).intValue();
        boolean isTotal = input.get("isTotal") == null || Boolean.TRUE.equals(input.get("isTotal"));
        int oldTotal = input.get("oldTotal") == null ? 0 : ((Number) input.get("oldTotal")).intValue();
        String search = input.get("search") == null ? null : String.valueOf(input.get("search"));
        String cateId = input.get("cateId") == null ? null : String.valueOf(input.get("cateId"));
        String sortType = input.get("sortType") == null ? null : String.valueOf(input.get("sortType"));
        String sortVal = input.get("sortVal") == null ? null : String.valueOf(input.get("sortVal"));

        @SuppressWarnings("unchecked")
        Map<String, Object> order = (Map<String, Object>) input.get("orderBy");

        String like = PagingUtil.like(search);
        Map<String, Object> pageResult = PagingUtil.query(newsMapper, () -> {
            QueryWrapper<AxNews> q = Wrappers.query();
            q.eq("pid", pid()).eq("news_status", 1);
            if (cateId != null && !cateId.isEmpty() && !"0".equals(cateId)) {
                q.eq("news_cate_id", cateId);
            }
            if (like != null) {
                q.like("news_title", search);
            }
            if ("sort".equals(sortType) && "new".equals(sortVal)) {
                q.orderByDesc("news_add_time");
            } else if ("sort".equals(sortType) && "view".equals(sortVal)) {
                q.orderByDesc("news_view_cnt", "news_add_time");
            } else if (order != null && !order.isEmpty()) {
                for (Map.Entry<String, Object> e : order.entrySet()) {
                    String col = e.getKey().replace("NEWS_", "news_").toLowerCase(Locale.ROOT);
                    boolean asc = "asc".equalsIgnoreCase(String.valueOf(e.getValue()));
                    q.orderBy(true, asc, col);
                }
            } else {
                q.orderByAsc("news_order").orderByDesc("news_add_time");
            }
            return q;
        }, page, size, isTotal, oldTotal);

        @SuppressWarnings("unchecked")
        List<AxNews> list = (List<AxNews>) pageResult.get("list");
        List<Map<String, Object>> out = new ArrayList<>();
        for (AxNews n : list) {
            Map<String, Object> m = newsToMap(n);
            m.put("NEWS_ADD_TIME", TimeUtil.timestamp2Time(n.getNewsAddTime(), "Y-M-D"));
            out.add(transNewsItem(m));
        }
        pageResult.put("list", out);
        return pageResult;
    }

    public Map<String, Object> viewNews(String id) {
        AxNews n = newsMapper.selectOne(new LambdaQueryWrapper<AxNews>()
                .eq(AxNews::getPid, pid())
                .eq(AxNews::getId, id)
                .eq(AxNews::getNewsStatus, 1));
        if (n == null) {
            return null;
        }
        Map<String, Object> m = newsToMap(n);
        m.put("NEWS_ADD_TIME", TimeUtil.timestamp2Time(n.getNewsAddTime(), "Y-M-D"));
        return m;
    }

    private Map<String, Object> newsToMap(AxNews n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", n.getId());
        m.put("NEWS_TITLE", n.getNewsTitle());
        m.put("NEWS_DESC", n.getNewsDesc());
        m.put("NEWS_CONTENT", JsonUtil.parseList(n.getNewsContent()));
        m.put("NEWS_PIC", JsonUtil.parseList(n.getNewsPic()));
        m.put("NEWS_CATE_ID", n.getNewsCateId());
        m.put("NEWS_CATE_NAME", n.getNewsCateName());
        m.put("NEWS_ADD_TIME", n.getNewsAddTime());
        m.put("NEWS_STATUS", n.getNewsStatus());
        m.put("NEWS_TYPE", n.getNewsType());
        m.put("NEWS_URL", n.getNewsUrl());
        m.put("NEWS_VIEW_CNT", n.getNewsViewCnt());
        return m;
    }

    private Map<String, Object> transNewsItem(Map<String, Object> row) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("type", "news");
        node.put("_id", row.get("_id"));
        node.put("title", row.get("NEWS_TITLE"));
        node.put("desc", row.get("NEWS_DESC"));
        node.put("ext", row.get("NEWS_ADD_TIME"));
        List<?> pics = (List<?>) row.get("NEWS_PIC");
        node.put("pic", pics != null && !pics.isEmpty() ? pics.get(0) : null);
        return node;
    }

    public static List<Map<String, Object>> transMeetList(List<Map<String, Object>> list) {
        return list.stream().map(m -> {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("type", "meet");
            node.put("_id", m.get("_id"));
            node.put("title", m.get("MEET_TITLE"));
            @SuppressWarnings("unchecked")
            Map<String, Object> style = (Map<String, Object>) m.get("MEET_STYLE_SET");
            node.put("desc", style != null ? style.get("desc") : "");
            node.put("ext", m.get("openRule"));
            node.put("pic", style != null ? style.get("pic") : null);
            return node;
        }).collect(Collectors.toList());
    }

    public static List<Map<String, Object>> transStudyList(List<Map<String, Object>> list) {
        return list.stream().map(m -> {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("type", "study");
            node.put("_id", m.get("_id"));
            node.put("title", m.get("ROOM_TITLE"));
            @SuppressWarnings("unchecked")
            Map<String, Object> style = (Map<String, Object>) m.get("ROOM_STYLE_SET");
            Object desc = style != null && style.get("desc") != null ? style.get("desc") : m.get("ROOM_DESC");
            node.put("desc", desc == null ? "" : String.valueOf(desc));
            node.put("ext", m.get("openRule"));
            node.put("pic", style != null ? style.get("pic") : null);
            return node;
        }).collect(Collectors.toList());
    }
}
