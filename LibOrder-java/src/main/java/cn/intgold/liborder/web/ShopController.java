package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.service.ShopBizService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
public class ShopController extends BaseUserController {

    private final ShopBizService shopBizService;

    /**
     * GET /api/shop/list?latitude=30.67&longitude=104.06&search=关键字
     */
    @GetMapping("/list")
    public CloudResult list(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        requireUser(request);
        try {
            Map<String, Object> params = new java.util.HashMap<>();
            if (latitude != null) params.put("latitude", latitude);
            if (longitude != null) params.put("longitude", longitude);
            if (search != null) params.put("search", search);
            return CloudResult.ok(shopBizService.getShopList(params));
        } finally {
            clearContext();
        }
    }

    /**
     * GET /api/shop/{id}
     */
    @GetMapping("/{id}")
    public CloudResult view(@PathVariable String id, HttpServletRequest request) {
        requireUser(request);
        try {
            return CloudResult.ok(shopBizService.viewShop(id));
        } finally {
            clearContext();
        }
    }
}
