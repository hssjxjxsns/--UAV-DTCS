package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.service.DemElevationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 高程查询控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/elevation")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class ElevationController {
    
    private final DemElevationService elevationService;
    
    /**
     * 健康检查
     * GET /api/elevation/health
     */
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("loaded", elevationService.isLoaded());
        data.put("message", elevationService.isLoaded() ? "DEM 数据已加载" : "DEM 数据未加载");
        return Result.success(data);
    }

    /**
     * 查询单点高程
     * GET /api/elevation/single?lng=114.0579&lat=22.5431
     *
     * @param lng 经度
     * @param lat 纬度
     * @return 高程值（米）
     */
    @GetMapping("/single")
    public Result<Map<String, Object>> getElevation(
            @RequestParam(name = "lng", required = true) double lng,
            @RequestParam(name = "lat", required = true) double lat) {
        log.info("收到高程查询请求: lng={}, lat={}", lng, lat);
        double elevation = elevationService.getElevation(lng, lat);
        log.info("高程查询结果: elevation={}", elevation);

        Map<String, Object> data = new HashMap<>();
        data.put("lng", lng);
        data.put("lat", lat);
        data.put("elevation", elevation);
        data.put("unit", "meters");

        return Result.success(data);
    }
    
    /**
     * 批量查询高程
     * POST /api/elevation/batch
     *
     * Body: [{"lng": 114.0579, "lat": 22.5431}, {"lng": 114.0580, "lat": 22.5432}]
     *
     * @param coordinates 坐标列表
     * @return 高程列表
     */
    @PostMapping("/batch")
    public Result<List<Map<String, Object>>> getElevations(@RequestBody List<Map<String, Double>> coordinates) {
        Map<String, double[]> coordMap = new HashMap<>();

        for (int i = 0; i < coordinates.size(); i++) {
            Map<String, Double> coord = coordinates.get(i);
            String key = String.valueOf(i);
            coordMap.put(key, new double[]{coord.get("lng"), coord.get("lat")});
        }

        Map<String, Double> results = elevationService.getElevations(coordMap);

        // 转换为列表格式
        List<Map<String, Object>> resultList = new java.util.ArrayList<>();
        for (int i = 0; i < coordinates.size(); i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("index", i);
            item.put("lng", coordinates.get(i).get("lng"));
            item.put("lat", coordinates.get(i).get("lat"));
            item.put("elevation", results.get(String.valueOf(i)));
            resultList.add(item);
        }

        return Result.success(resultList);
    }

    /**
     * 查询区域平均高程
     * GET /api/elevation/average?minLon=114.0&maxLon=114.5&minLat=22.5&maxLat=23.0&sampleSize=10
     *
     * @param minLon 最小经度
     * @param maxLon 最大经度
     * @param minLat 最小纬度
     * @param maxLat 最大纬度
     * @param sampleSize 采样点数（默认10）
     * @return 平均高程
     */
    @GetMapping("/average")
    public Result<Map<String, Object>> getAverageElevation(
            @RequestParam double minLon,
            @RequestParam double maxLon,
            @RequestParam double minLat,
            @RequestParam double maxLat,
            @RequestParam(defaultValue = "10") int sampleSize) {

        double avgElevation = elevationService.getAverageElevation(
            minLon, maxLon, minLat, maxLat, sampleSize);

        Map<String, Object> data = new HashMap<>();
        data.put("minLon", minLon);
        data.put("maxLon", maxLon);
        data.put("minLat", minLat);
        data.put("maxLat", maxLat);
        data.put("averageElevation", avgElevation);
        data.put("unit", "meters");

        return Result.success(data);
    }
}
