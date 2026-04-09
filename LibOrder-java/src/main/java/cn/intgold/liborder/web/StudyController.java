package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.service.StudyBizService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyController extends BaseUserController {

    private final StudyBizService studyBizService;

    /**
     * GET /api/study/room/{id}
     */
    @GetMapping("/room/{id}")
    public CloudResult viewRoom(@PathVariable String id, HttpServletRequest request) {
        requireUser(request);
        try {
            return CloudResult.ok(studyBizService.viewRoom(id));
        } finally {
            clearContext();
        }
    }

    /**
     * GET /api/study/room/{roomId}/day-seats?day=2026-04-15
     */
    @GetMapping("/room/{roomId}/day-seats")
    public CloudResult roomDaySeats(
            @PathVariable String roomId,
            @RequestParam String day,
            HttpServletRequest request) {
        requireUser(request);
        try {
            return CloudResult.ok(studyBizService.viewRoomDaySeats(roomId, day));
        } finally {
            clearContext();
        }
    }

    /**
     * POST /api/study/detail-for-join
     * Body: { roomId, day, start, end, seatId }
     */
    @PostMapping("/detail-for-join")
    public CloudResult detailForJoin(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            return CloudResult.ok(studyBizService.detailForJoinRange(openId,
                    body.get("roomId"), body.get("day"),
                    body.get("start"), body.get("end"), body.get("seatId")));
        } finally {
            clearContext();
        }
    }

    /**
     * POST /api/study/book
     * Body: { roomId, day, start, end, seatId, forms: [...] }
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/book")
    public CloudResult book(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            studyBizService.requireUserPhone(openId);
            List<Map<String, Object>> forms = null;
            Object f = body.get("forms");
            if (f instanceof List) {
                forms = (List<Map<String, Object>>) f;
            }
            Map<String, Object> result = studyBizService.bookRange(openId,
                    str(body, "roomId"), str(body, "day"),
                    str(body, "start"), str(body, "end"),
                    str(body, "seatId"), forms);
            return CloudResult.ok(result);
        } finally {
            clearContext();
        }
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }
}
