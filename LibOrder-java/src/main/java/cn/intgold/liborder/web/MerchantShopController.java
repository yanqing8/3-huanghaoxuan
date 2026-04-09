package cn.intgold.liborder.web;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxMerchant;
import cn.intgold.liborder.entity.AxShop;
import cn.intgold.liborder.mapper.AxMerchantMapper;
import cn.intgold.liborder.mapper.AxShopMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@RestController
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
public class MerchantShopController extends BaseWebController {

    private final AxShopMapper shopMapper;
    private final AxMerchantMapper merchantMapper;
    private final AppProperties appProperties;

    @GetMapping("/shop")
    public CloudResult getShop(HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, merchantId).last("LIMIT 1"));
        if (shop == null) {
            AxMerchant m = merchantMapper.selectById(merchantId);
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("id", null);
            empty.put("name", m != null ? m.getMerchantName() : "");
            empty.put("coverUrl", "");
            empty.put("open", true);
            empty.put("intro", "");
            empty.put("phone", "");
            empty.put("address", "");
            empty.put("longitude", null);
            empty.put("latitude", null);
            empty.put("priceNote", "");
            return CloudResult.ok(empty);
        }
        return CloudResult.ok(shopToMap(shop));
    }

    @PostMapping("/shop")
    public CloudResult saveShop(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String merchantId = requireMerchant(req);
        AxShop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<AxShop>().eq(AxShop::getMerchantId, merchantId).last("LIMIT 1"));

        boolean isNew = (shop == null);
        if (isNew) {
            shop = new AxShop();
            shop.setId(TimeUtil.makeId());
            shop.setPid(appProperties.getDefaultPid());
            shop.setMerchantId(merchantId);
            shop.setShopStatus(1);
            shop.setShopOrder(0);
            shop.setShopAddTime(TimeUtil.nowMs());
        }

        shop.setShopName(str(body, "name"));
        shop.setShopDesc(str(body, "intro"));
        shop.setShopPhone(str(body, "phone"));
        shop.setShopAddress(str(body, "address"));
        shop.setShopCover(str(body, "coverUrl"));

        Object openVal = body.get("open");
        shop.setShopOpen(Boolean.TRUE.equals(openVal) ? 1 : 0);

        if (body.get("longitude") != null)
            shop.setShopLongitude(new BigDecimal(String.valueOf(body.get("longitude"))));
        if (body.get("latitude") != null)
            shop.setShopLatitude(new BigDecimal(String.valueOf(body.get("latitude"))));

        String priceNote = str(body, "priceNote");
        shop.setShopTags(priceNote);
        shop.setShopEditTime(TimeUtil.nowMs());

        if (isNew) {
            shopMapper.insert(shop);
        } else {
            shopMapper.updateById(shop);
        }
        AxMerchant m = merchantMapper.selectById(merchantId);
        audit(req, m != null ? m.getMerchantAccount() : merchantId, "merchant", "店铺设置", "保存店铺信息");
        return CloudResult.ok(Map.of("id", shop.getId()));
    }

    @PostMapping("/upload")
    public CloudResult upload(@RequestParam("file") MultipartFile file, HttpServletRequest req) throws IOException {
        requireMerchant(req);
        if (file.isEmpty()) throw new BizException("文件为空");
        Path root = Path.of(appProperties.getFileUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(root);
        String ext = "";
        String original = file.getOriginalFilename();
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        Path target = root.resolve("shop").resolve(name);
        Files.createDirectories(target.getParent());
        file.transferTo(target.toFile());
        String url = "/uploads/shop/" + name;
        return CloudResult.ok(Map.of("url", url));
    }

    private Map<String, Object> shopToMap(AxShop s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getShopName());
        m.put("coverUrl", s.getShopCover() != null ? s.getShopCover() : "");
        m.put("open", s.getShopOpen() != null && s.getShopOpen() == 1);
        m.put("intro", s.getShopDesc() != null ? s.getShopDesc() : "");
        m.put("phone", s.getShopPhone() != null ? s.getShopPhone() : "");
        m.put("address", s.getShopAddress() != null ? s.getShopAddress() : "");
        m.put("longitude", s.getShopLongitude());
        m.put("latitude", s.getShopLatitude());
        m.put("priceNote", s.getShopTags() != null ? s.getShopTags() : "");
        return m;
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }
}
