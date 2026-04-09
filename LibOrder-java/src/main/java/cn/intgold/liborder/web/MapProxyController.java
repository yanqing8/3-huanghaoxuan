package cn.intgold.liborder.web;

import cn.intgold.liborder.common.CloudResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@RestController
@RequestMapping("/api/web/map")
public class MapProxyController extends BaseWebController {

    private static final String MAP_KEY = "QBHBZ-J2BCV-MBRPY-5M4JB-RG2NQ-NCB7Z";
    private static final String MAP_SK = "nG8qIXp59j404eNHmjxWt1tU7Dyy1hYa";
    private static final String BASE_URL = "https://apis.map.qq.com";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/search")
    public CloudResult search(@RequestParam String keyword,
                              @RequestParam(defaultValue = "27.5494") double lat,
                              @RequestParam(defaultValue = "109.9594") double lng,
                              @RequestParam(defaultValue = "50000") int radius,
                              jakarta.servlet.http.HttpServletRequest req) {
        requireWeb(req, null);

        String path = "/ws/place/v1/search";
        Map<String, String> params = new TreeMap<>();
        params.put("keyword", keyword);
        params.put("boundary", "nearby(" + lat + "," + lng + "," + radius + ")");
        params.put("page_size", "10");
        params.put("key", MAP_KEY);
        params.put("output", "json");

        String sig = sign(path, params);
        String url = BASE_URL + path + "?" + buildQuery(params) + "&sig=" + sig;

        return proxyCall(url);
    }

    @GetMapping("/geocode")
    public CloudResult geocode(@RequestParam String address,
                               jakarta.servlet.http.HttpServletRequest req) {
        requireWeb(req, null);

        String path = "/ws/geocoder/v1/";
        Map<String, String> params = new TreeMap<>();
        params.put("address", address);
        params.put("key", MAP_KEY);
        params.put("output", "json");

        String sig = sign(path, params);
        String url = BASE_URL + path + "?" + buildQuery(params) + "&sig=" + sig;

        return proxyCall(url);
    }

    @GetMapping("/reverse-geocode")
    public CloudResult reverseGeocode(@RequestParam double lat,
                                      @RequestParam double lng,
                                      jakarta.servlet.http.HttpServletRequest req) {
        requireWeb(req, null);

        String path = "/ws/geocoder/v1/";
        Map<String, String> params = new TreeMap<>();
        params.put("location", lat + "," + lng);
        params.put("key", MAP_KEY);
        params.put("output", "json");

        String sig = sign(path, params);
        String url = BASE_URL + path + "?" + buildQuery(params) + "&sig=" + sig;

        return proxyCall(url);
    }

    private CloudResult proxyCall(String url) {
        try {
            String json = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(json);
            int status = root.path("status").asInt(-1);
            if (status == 0) {
                return CloudResult.ok(objectMapper.readValue(json, Map.class));
            }
            return CloudResult.dataError(root.path("message").asText("地图服务异常"));
        } catch (Exception e) {
            return CloudResult.dataError("地图服务请求失败: " + e.getMessage());
        }
    }

    private String sign(String path, Map<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder(path).append("?");
        boolean first = true;
        for (Map.Entry<String, String> e : sortedParams.entrySet()) {
            if (!first) sb.append("&");
            sb.append(e.getKey()).append("=").append(e.getValue());
            first = false;
        }
        sb.append(MAP_SK);
        return md5(sb.toString());
    }

    private String buildQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (!first) sb.append("&");
            sb.append(e.getKey()).append("=")
              .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            first = false;
        }
        return sb.toString();
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b & 0xff));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("MD5 计算失败", e);
        }
    }
}
