package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.service.StudyBizService;
import cn.intgold.liborder.util.TimeUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/booking")
@RequiredArgsConstructor
public class BookingController extends BaseUserController {

    private final StudyBizService studyBizService;

    /**
     * GET /api/booking/my-list?page=1&size=20&sortType=timedesc
     */
    @GetMapping("/my-list")
    public CloudResult myList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortType,
            HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            Map<String, Object> params = new java.util.HashMap<>();
            params.put("page", page);
            params.put("size", size);
            if (sortType != null) params.put("sortType", sortType);
            return CloudResult.ok(studyBizService.getMyBookList(openId, params));
        } finally {
            clearContext();
        }
    }

    /**
     * GET /api/booking/{id}
     */
    @GetMapping("/{id}")
    public CloudResult detail(@PathVariable String id, HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            var b = studyBizService.getMyBookDetail(openId, id);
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
            return CloudResult.ok(b);
        } finally {
            clearContext();
        }
    }

    /**
     * POST /api/booking/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    public CloudResult cancel(@PathVariable String id, HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            studyBizService.cancelMyBook(openId, id);
            return CloudResult.ok();
        } finally {
            clearContext();
        }
    }

    /**
     * GET /api/booking/today
     */
    @GetMapping("/today")
    public CloudResult today(HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            String day = TimeUtil.timeYmd();
            return CloudResult.ok(studyBizService.getMyBookSomeday(openId, day));
        } finally {
            clearContext();
        }
    }
}
