package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.service.HomeService;
import cn.intgold.liborder.service.PassportService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class ProfileController extends BaseUserController {

    private final PassportService passportService;
    private final HomeService homeService;

    /**
     * GET /api/user/profile
     */
    @GetMapping("/profile")
    public CloudResult profile(HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            return CloudResult.ok(passportService.getMyDetail(openId));
        } finally {
            clearContext();
        }
    }

    /**
     * POST /api/user/edit
     * Body: { name, mobile, city, work, trade }
     */
    @PostMapping("/edit")
    public CloudResult edit(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String openId = requireUser(request);
        try {
            passportService.editBase(openId, body);
            return CloudResult.ok();
        } finally {
            clearContext();
        }
    }

    /**
     * GET /api/setup
     */
    @GetMapping("/setup")
    public CloudResult setup(HttpServletRequest request) {
        requireUser(request);
        try {
            return CloudResult.ok(homeService.getSetupAll());
        } finally {
            clearContext();
        }
    }
}
