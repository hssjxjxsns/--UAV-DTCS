package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.service.LocationSearchService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 位置搜索控制器
 * 提供位置搜索、地理编码、POI搜索等接口
 */
@RestController
@RequestMapping("/api/location")
public class LocationSearchController {

    private final LocationSearchService locationSearchService;

    public LocationSearchController(LocationSearchService locationSearchService) {
        this.locationSearchService = locationSearchService;
    }

    /**
     * 位置搜索（地理编码）
     * POST /api/location/search
     * 请求体: { "keyword": "搜索关键词" }
     */
    @PostMapping("/search")
    public Result<?> searchLocation(@RequestBody Map<String, String> request) {
        String keyword = request.get("keyword");

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("请输入搜索关键词");
        }

        Map<String, Object> result = locationSearchService.searchLocation(keyword.trim());

        if ((Boolean) result.get("success")) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }

    /**
     * POI搜索
     * GET /api/location/poi?keyword=关键词&city=城市
     */
    @GetMapping("/poi")
    public Result<?> searchPOI(
            @RequestParam String keyword,
            @RequestParam(required = false) String city) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("请输入搜索关键词");
        }

        Map<String, Object> result = locationSearchService.searchPOI(keyword.trim(), city);

        if ((Boolean) result.get("success")) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }

    /**
     * 逆地理编码（坐标转地址）
     * GET /api/location/reverse?lng=经度&lat=纬度
     */
    @GetMapping("/reverse")
    public Result<?> reverseGeocode(
            @RequestParam String lng,
            @RequestParam String lat) {

        if (lng == null || lat == null || lng.trim().isEmpty() || lat.trim().isEmpty()) {
            return Result.error("请提供经纬度坐标");
        }

        Map<String, Object> result = locationSearchService.reverseGeocode(lng.trim(), lat.trim());

        if ((Boolean) result.get("success")) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
