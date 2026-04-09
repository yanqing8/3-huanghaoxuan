package cn.intgold.liborder.service;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.ErrorCodes;
import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxAdmin;
import cn.intgold.liborder.security.JwtService;
import cn.intgold.liborder.util.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CloudFacade {

    private final JwtService jwtService;
    private final AppProperties appProperties;
    private final HomeService homeService;
    private final PassportService passportService;
    private final NewsApiService newsApiService;
    private final MeetBizService meetBizService;
    private final StudyBizService studyBizService;
    private final StudyAdminService studyAdminService;
    private final ShopBizService shopBizService;
    private final AdminAuthService adminAuthService;
    private final AdminReadService adminReadService;
    private final AdminWriteService adminWriteService;
    private final CalendarCache calendarCache;

    public Object dispatch(String route, String token, String pid, Map<String, Object> params, String clientIp) {
        String r = route == null ? "" : route.trim().toLowerCase(Locale.ROOT);
        if (pid == null || pid.isBlank()) {
            pid = appProperties.getDefaultPid();
        }

        if ("admin/login".equals(r)) {
            RequestContext.set(pid, "admin", clientIp);
            try {
                String name = mustStr(params, "name");
                String pwd = mustStr(params, "pwd");
                return adminAuthService.adminLogin(name, pwd);
            } finally {
                RequestContext.clear();
            }
        }

        boolean adminRoute = r.startsWith("admin/");
        if (adminRoute) {
            RequestContext.set(pid, "admin", clientIp);
            try {
                AxAdmin admin = adminAuthService.requireAdmin(token);
                return handleAdmin(r, params, admin);
            } finally {
                RequestContext.clear();
            }
        }

        String openId = jwtService.parseUserOpenId(token);
        if (openId == null || openId.isBlank()) {
            throw new BizException("请先登录", ErrorCodes.DATA);
        }
        RequestContext.set(pid, openId, clientIp);
        try {
            return handleUser(r, params, openId);
        } finally {
            RequestContext.clear();
        }
    }

    private Object handleUser(String r, Map<String, Object> p, String openId) {
        return switch (r) {
            case "home/setup_all" -> homeService.getSetupAll();
            case "passport/my_detail" -> passportService.getMyDetail(openId);
            case "passport/phone" -> {
                Object cid = p.get("cloudID");
                if (cid == null) {
                    cid = p.get("code");
                }
                String codeStr = cid == null ? "" : String.valueOf(cid).trim();
                String phone = codeStr.isEmpty() ? "" : Optional.ofNullable(passportService.getPhone(codeStr)).orElse("");
                yield Map.of("phone", phone);
            }
            case "passport/edit_base" -> {
                passportService.editBase(openId, p);
                yield null;
            }
            case "news/home_list" -> newsApiService.getHomeNewsList();
            case "news/list" -> newsApiService.getNewsList(p);
            case "news/view" -> newsApiService.viewNews(mustStr(p, "id"));
            case "meet/list" -> {
                Map<String, Object> res = meetBizService.getMeetListUser(p);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> list = (List<Map<String, Object>>) res.get("list");
                res.put("list", NewsApiService.transMeetList(list));
                yield res;
            }
            case "meet/list_by_day" -> meetBizService.getMeetListByDayCached(mustStr(p, "day"));
            case "meet/list_has_day" -> meetBizService.getHasDaysFromDayCached(mustStr(p, "day"));
            case "meet/view" -> meetBizService.viewMeet(mustStr(p, "id"));
            case "meet/detail_for_join" -> meetBizService.detailForJoin(openId, mustStr(p, "meetId"), mustStr(p, "timeMark"));
            case "meet/before_join" -> {
                meetBizService.beforeJoin(openId, mustStr(p, "meetId"), mustStr(p, "timeMark"));
                yield null;
            }
            case "meet/join" -> meetBizService.join(openId, mustStr(p, "meetId"), mustStr(p, "timeMark"), castForms(p.get("forms")));
            case "my/my_join_list" -> meetBizService.getMyJoinList(openId, p);
            case "my/my_join_cancel" -> {
                meetBizService.cancelMyJoin(openId, mustStr(p, "joinId"));
                yield null;
            }
            case "my/my_join_detail" -> {
                var j = meetBizService.getMyJoinDetail(openId, mustStr(p, "joinId"));
                if (j != null) {
                    j.put("JOIN_STATUS_DESC", joinStatusDesc(((Number) j.get("JOIN_STATUS")).intValue()));
                    j.put("JOIN_ADD_TIME", TimeUtil.timestamp2Time(((Number) j.get("JOIN_ADD_TIME")).longValue()));
                }
                yield j;
            }
            case "my/my_join_someday" -> meetBizService.getMyJoinSomeday(openId, mustStr(p, "day"));
            case "my/my_join_checkin" -> meetBizService.userSelfCheckin(openId, mustStr(p, "timeMark"));
            case "shop/list" -> shopBizService.getShopList(p);
            case "shop/view" -> shopBizService.viewShop(mustStr(p, "id"));
            case "study/room_list" -> {
                Map<String, Object> res = studyBizService.getRoomListUser(p);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> list = (List<Map<String, Object>>) res.get("list");
                res.put("list", NewsApiService.transStudyList(list));
                yield res;
            }
            case "study/room_view" -> studyBizService.viewRoom(mustStr(p, "id"));
            case "study/room_day_seats" -> studyBizService.viewRoomDaySeats(mustStr(p, "roomId"), mustStr(p, "day"));
            case "study/detail_for_join" -> studyBizService.detailForJoin(openId, mustStr(p, "roomId"), mustStr(p, "timeMark"), mustStr(p, "seatId"));
            case "study/detail_for_join_range" -> studyBizService.detailForJoinRange(openId, mustStr(p, "roomId"),
                    mustStr(p, "day"), mustStr(p, "start"), mustStr(p, "end"), mustStr(p, "seatId"));
            case "study/before_book" -> {
                studyBizService.beforeBook(openId, mustStr(p, "roomId"), mustStr(p, "timeMark"), mustStr(p, "seatId"));
                yield null;
            }
            case "study/before_book_range" -> {
                studyBizService.beforeBookRange(openId, mustStr(p, "roomId"), mustStr(p, "day"),
                        mustStr(p, "start"), mustStr(p, "end"), mustStr(p, "seatId"));
                yield null;
            }
            case "study/book" -> studyBizService.book(openId, mustStr(p, "roomId"), mustStr(p, "timeMark"), mustStr(p, "seatId"), castForms(p.get("forms")));
            case "study/book_range" -> studyBizService.bookRange(openId, mustStr(p, "roomId"), mustStr(p, "day"),
                    mustStr(p, "start"), mustStr(p, "end"), mustStr(p, "seatId"), castForms(p.get("forms")));
            case "study/my_list" -> studyBizService.getMyBookList(openId, p);
            case "study/my_detail" -> {
                var b = studyBizService.getMyBookDetail(openId, mustStr(p, "id"));
                if (b != null) {
                    int st = ((Number) b.get("BOOK_STATUS")).intValue();
                    b.put("BOOK_STATUS_DESC", st == StudyBizService.BOOK_OK ? "预约成功"
                            : st == StudyBizService.BOOK_CANCEL ? "已取消"
                            : st == StudyBizService.BOOK_ADMIN ? "系统取消" : "unknown");
                    Object at = b.get("BOOK_ADD_TIME");
                    if (at instanceof Number n) {
                        b.put("BOOK_ADD_TIME", TimeUtil.timestamp2Time(n.longValue(), "Y-M-D h:m"));
                    }
                    String day = String.valueOf(b.get("BOOK_DAY"));
                    b.put("BOOK_DAY_CHN", TimeUtil.fmtDateChn(day) + " (" + TimeUtil.week(day) + ")");
                }
                yield b;
            }
            case "study/my_cancel" -> {
                studyBizService.cancelMyBook(openId, mustStr(p, "bookId"));
                yield null;
            }
            case "study/my_someday" -> studyBizService.getMyBookSomeday(openId, mustStr(p, "day"));
            case "test/test" -> Map.of("ok", true);
            case "test/meet_test_join" -> throw new BizException("测试接口已关闭");
            default -> throw new BizException("路由不存在", ErrorCodes.SVR);
        };
    }

    private static String joinStatusDesc(int s) {
        return switch (s) {
            case MeetBizService.JOIN_STATUS_SUCC -> "预约成功";
            case MeetBizService.JOIN_STATUS_CANCEL -> "已取消";
            case MeetBizService.JOIN_STATUS_ADMIN_CANCEL -> "系统取消";
            default -> "unknown";
        };
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castForms(Object o) {
        if (!(o instanceof List)) {
            throw new BizException("表单数据错误", ErrorCodes.DATA);
        }
        List<?> raw = (List<?>) o;
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object x : raw) {
            if (x instanceof Map) {
                out.add((Map<String, Object>) x);
            }
        }
        return out;
    }

    private Object handleAdmin(String r, Map<String, Object> p, AxAdmin admin) {
        return switch (r) {
            case "admin/home" -> adminReadService.adminHome();
            case "admin/clear_cache" -> {
                calendarCache.clearAll();
                yield null;
            }
            case "admin/setup_about" -> {
                adminWriteService.setupAbout(p);
                yield null;
            }
            case "admin/setup_contact" -> {
                adminWriteService.setupContact(p);
                yield null;
            }
            case "admin/setup_qr" -> adminReadService.genMiniQrStub();
            case "admin/news_list" -> adminReadService.getNewsList(p);
            case "admin/news_insert" -> adminWriteService.insertNews(admin, p);
            case "admin/news_edit" -> {
                adminWriteService.editNews(p);
                yield null;
            }
            case "admin/news_del" -> {
                adminWriteService.delNews(p);
                yield null;
            }
            case "admin/news_sort" -> {
                adminWriteService.sortNews(p);
                yield null;
            }
            case "admin/news_status" -> {
                adminWriteService.statusNews(p);
                yield null;
            }
            case "admin/news_update_pic" -> {
                adminWriteService.updateNewsPic(p);
                yield null;
            }
            case "admin/news_update_content" -> {
                adminWriteService.updateNewsContent(p);
                yield null;
            }
            case "admin/news_detail" -> adminReadService.getNewsDetail(mustStr(p, "id"));
            case "admin/meet_list" -> adminReadService.getMeetList(p);
            case "admin/meet_join_list" -> adminReadService.getJoinList(p);
            case "admin/meet_detail" -> adminReadService.getMeetDetail(mustStr(p, "id"));
            case "admin/meet_day_list" -> adminReadService.getDayList(mustStr(p, "meetId"), mustStr(p, "start"), mustStr(p, "end"));
            case "admin/meet_insert" -> adminWriteService.insertMeet(admin, p);
            case "admin/meet_edit" -> {
                adminWriteService.editMeet(admin, p);
                yield null;
            }
            case "admin/meet_del" -> {
                adminWriteService.delMeet(p);
                yield null;
            }
            case "admin/meet_update_content" -> {
                adminWriteService.updateMeetContent(p);
                yield null;
            }
            case "admin/meet_update_style" -> {
                adminWriteService.updateMeetStyleSet(p);
                yield null;
            }
            case "admin/meet_sort" -> {
                adminWriteService.sortMeet(p);
                yield null;
            }
            case "admin/meet_status" -> {
                adminWriteService.statusMeet(p);
                yield null;
            }
            case "admin/meet_cancel_time_join" -> {
                adminWriteService.cancelJoinByTimeMark(p);
                yield null;
            }
            case "admin/join_status" -> {
                adminWriteService.statusJoin(admin, p);
                yield null;
            }
            case "admin/join_del" -> {
                adminWriteService.delJoin(p);
                yield null;
            }
            case "admin/join_scan" -> {
                adminWriteService.scanJoin(p);
                yield null;
            }
            case "admin/join_checkin" -> {
                adminWriteService.checkinJoin(p);
                yield null;
            }
            case "admin/self_checkin_qr" -> adminWriteService.genSelfCheckinQr(p);
            case "admin/join_data_get" -> adminWriteService.joinDataGet(p);
            case "admin/join_data_export" -> adminWriteService.joinDataExport(p);
            case "admin/join_data_del" -> {
                adminWriteService.joinDataDel();
                yield null;
            }
            case "admin/temp_insert" -> adminWriteService.insertTemp(p);
            case "admin/temp_edit" -> {
                adminWriteService.editTemp(p);
                yield null;
            }
            case "admin/temp_del" -> {
                adminWriteService.delTemp(p);
                yield null;
            }
            case "admin/temp_list" -> adminReadService.getTempList(p);
            case "admin/log_list" -> adminReadService.getLogList(p);
            case "admin/user_list" -> adminReadService.getUserList(p);
            case "admin/user_detail" -> adminReadService.getUserDetail(mustStr(p, "id"));
            case "admin/user_del" -> {
                adminWriteService.delUser(p);
                yield null;
            }
            case "admin/user_data_get" -> adminWriteService.userDataGet(p);
            case "admin/user_data_export" -> adminWriteService.userDataExport(p);
            case "admin/user_data_del" -> {
                adminWriteService.userDataDel();
                yield null;
            }
            case "admin/study_room_list" -> studyAdminService.getRoomList(p);
            case "admin/study_room_detail" -> studyAdminService.getRoomDetail(mustStr(p, "id"));
            case "admin/study_day_list" -> studyAdminService.getDayList(mustStr(p, "roomId"), mustStr(p, "start"), mustStr(p, "end"));
            case "admin/study_seat_list" -> studyAdminService.getSeatList(mustStr(p, "roomId"));
            case "admin/study_room_insert" -> studyAdminService.insertRoom(admin, p);
            case "admin/study_room_edit" -> {
                studyAdminService.editRoom(p);
                yield null;
            }
            case "admin/study_room_del" -> {
                studyAdminService.delRoom(p);
                yield null;
            }
            case "admin/study_room_sort" -> {
                studyAdminService.sortRoom(p);
                yield null;
            }
            case "admin/study_room_status" -> {
                studyAdminService.statusRoom(p);
                yield null;
            }
            case "admin/study_seat_add" -> {
                studyAdminService.addSeat(p);
                yield null;
            }
            case "admin/study_seat_batch_add" -> studyAdminService.batchAddSeat(p);
            case "admin/study_seat_edit" -> {
                studyAdminService.editSeat(p);
                yield null;
            }
            case "admin/study_seat_del" -> {
                studyAdminService.delSeat(p);
                yield null;
            }
            case "admin/study_cancel_time_join" -> {
                studyAdminService.cancelBookingsByTimeMark(p);
                yield null;
            }
            default -> throw new BizException("路由不存在", ErrorCodes.SVR);
        };
    }

    private static String mustStr(Map<String, Object> p, String key) {
        Object v = p == null ? null : p.get(key);
        if (v == null || String.valueOf(v).isBlank()) {
            throw new BizException("缺少参数: " + key, ErrorCodes.DATA);
        }
        return String.valueOf(v);
    }
}
