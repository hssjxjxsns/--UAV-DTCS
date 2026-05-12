package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.service.LocationSearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 位置搜索服务实现类
 * 使用高德地图API进行位置搜索和地理编码
 */
@Service
@SuppressWarnings("unchecked")
public class LocationSearchServiceImpl implements LocationSearchService {

    private static final Logger logger = LoggerFactory.getLogger(LocationSearchServiceImpl.class);

    private static final String AMAP_BASE_URL = "https://restapi.amap.com/v3";

    @Value("${amap.key:}")
    private String amapKey;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public Map<String, Object> searchLocation(String keyword) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证API Key
            if (amapKey == null || amapKey.isEmpty()) {
                result.put("success", false);
                result.put("message", "未配置高德API Key");
                return result;
            }

            // 构建请求URL（使用UriComponentsBuilder避免重复编码）
            String url = UriComponentsBuilder.fromHttpUrl(AMAP_BASE_URL + "/geocode/geo")
                    .queryParam("address", keyword)
                    .queryParam("key", amapKey)
                    .queryParam("output", "JSON")
                    .build(false)  // false表示不进行URL编码
                    .toUriString();

            logger.info("位置搜索请求: keyword={}, url={}", keyword, url);

            // 调用高德API
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            logger.info("高德API返回: {}", response);

            if (response != null) {
                String status = String.valueOf(response.get("status"));

                if ("1".equals(status)) {
                    List<Map<String, Object>> geocodes = (List<Map<String, Object>>) response.get("geocodes");

                    if (geocodes != null && !geocodes.isEmpty()) {
                        // 提取搜索结果
                        List<Map<String, Object>> locations = new ArrayList<>();

                        for (Map<String, Object> geo : geocodes) {
                            Map<String, Object> locationInfo = new HashMap<>();
                            locationInfo.put("name", geo.get("name"));
                            locationInfo.put("formatted_address", geo.get("formatted_address"));
                            locationInfo.put("address", geo.get("address"));
                            locationInfo.put("level", geo.get("level"));
                            locationInfo.put("location", geo.get("location"));

                            locations.add(locationInfo);
                        }

                        result.put("success", true);
                        result.put("data", locations);
                        result.put("count", locations.size());
                        result.put("message", "搜索成功");
                    } else {
                        result.put("success", false);
                        result.put("message", "未找到该位置");
                    }
                } else {
                    // API返回错误
                    String infoCode = (String) response.get("infocode");
                    String info = (String) response.get("info");
                    logger.error("高德API错误: code={}, info={}", infoCode, info);

                    result.put("success", false);
                    result.put("message", "搜索失败: " + info);
                    result.put("code", infoCode);
                }
            } else {
                result.put("success", false);
                result.put("message", "API无响应");
            }

        } catch (Exception e) {
            logger.error("位置搜索异常: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "搜索服务异常，请稍后重试");
        }

        return result;
    }

    @Override
    public Map<String, Object> searchPOI(String keyword, String city) {
        Map<String, Object> result = new HashMap<>();

        try {
            if (amapKey == null || amapKey.isEmpty()) {
                result.put("success", false);
                result.put("message", "未配置高德API Key");
                return result;
            }

            // 构建请求URL（使用UriComponentsBuilder避免重复编码）
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(AMAP_BASE_URL + "/place/text")
                    .queryParam("keywords", keyword)
                    .queryParam("key", amapKey)
                    .queryParam("output", "JSON")
                    .queryParam("offset", "20")
                    .queryParam("page", "1");

            if (city != null && !city.isEmpty()) {
                builder.queryParam("city", city)
                       .queryParam("citylimit", "true");
            }

            String url = builder.build(false).toUriString();

            logger.info("POI搜索请求: keyword={}, city={}", keyword, city);

            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            logger.info("高德POI API返回: {}", response);

            if (response != null) {
                String status = String.valueOf(response.get("status"));

                if ("1".equals(status)) {
                    List<Map<String, Object>> pois = (List<Map<String, Object>>) response.get("pois");

                    if (pois != null && !pois.isEmpty()) {
                        List<Map<String, Object>> locations = new ArrayList<>();

                        for (Map<String, Object> poi : pois) {
                            Map<String, Object> locationInfo = new HashMap<>();
                            locationInfo.put("name", poi.get("name"));
                            locationInfo.put("address", poi.get("address"));
                            locationInfo.put("location", poi.get("location"));
                            locationInfo.put("tel", poi.get("tel"));
                            locationInfo.put("distance", poi.get("distance"));
                            locationInfo.put("pname", poi.get("pname"));
                            locationInfo.put("cityname", poi.get("cityname"));
                            locationInfo.put("adname", poi.get("adname"));

                            locations.add(locationInfo);
                        }

                        result.put("success", true);
                        result.put("data", locations);
                        result.put("count", locations.size());
                        result.put("message", "搜索成功");
                    } else {
                        result.put("success", false);
                        result.put("message", "未找到该地点");
                    }
                } else {
                    String infoCode = (String) response.get("infocode");
                    String info = (String) response.get("info");
                    logger.error("高德POI API错误: code={}, info={}", infoCode, info);

                    result.put("success", false);
                    result.put("message", "搜索失败: " + info);
                    result.put("code", infoCode);
                }
            } else {
                result.put("success", false);
                result.put("message", "API无响应");
            }

        } catch (Exception e) {
            logger.error("POI搜索异常: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "搜索服务异常，请稍后重试");
        }

        return result;
    }

    @Override
    public Map<String, Object> reverseGeocode(String lng, String lat) {
        Map<String, Object> result = new HashMap<>();

        try {
            if (amapKey == null || amapKey.isEmpty()) {
                result.put("success", false);
                result.put("message", "未配置高德API Key");
                return result;
            }

            String location = lng + "," + lat;

            // 构建请求URL（使用UriComponentsBuilder避免重复编码）
            String url = UriComponentsBuilder.fromHttpUrl(AMAP_BASE_URL + "/geocode/regeo")
                    .queryParam("location", location)
                    .queryParam("key", amapKey)
                    .queryParam("output", "JSON")
                    .queryParam("extensions", "all")
                    .queryParam("radius", "1000")
                    .build(false)
                    .toUriString();

            logger.info("逆地理编码请求: location={}, url={}, amapKey={}", location, url, amapKey.substring(0, Math.min(10, amapKey.length())) + "***");

            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            logger.info("高德逆地理编码API返回: {}", response);

            if (response != null) {
                String status = String.valueOf(response.get("status"));

                if ("1".equals(status)) {
                    Map<String, Object> regeocode = (Map<String, Object>) response.get("regeocode");

                    if (regeocode != null) {
                        Map<String, Object> addressComponent = (Map<String, Object>) regeocode.get("addressComponent");
                        String formattedAddress = (String) regeocode.get("formatted_address");

                        Map<String, Object> addressInfo = new HashMap<>();
                        addressInfo.put("formatted_address", formattedAddress != null ? formattedAddress : "");

                        if (addressComponent != null) {
                            addressInfo.put("country", addressComponent.get("country"));
                            addressInfo.put("province", addressComponent.get("province"));
                            addressInfo.put("city", addressComponent.get("city"));
                            addressInfo.put("district", addressComponent.get("district"));
                            addressInfo.put("township", addressComponent.get("township"));
                            addressInfo.put("street", addressComponent.get("street"));
                        }

                        result.put("success", true);
                        result.put("data", addressInfo);
                        result.put("message", "查询成功");
                    } else {
                        result.put("success", false);
                        result.put("message", "未找到该坐标的地址信息");
                    }
                } else {
                    String infoCode = (String) response.get("infocode");
                    String info = (String) response.get("info");
                    logger.error("高德逆地理编码API错误: code={}, info={}", infoCode, info);

                    result.put("success", false);
                    result.put("message", "查询失败: " + info);
                    result.put("code", infoCode);
                }
            } else {
                result.put("success", false);
                result.put("message", "API无响应");
            }

        } catch (Exception e) {
            logger.error("逆地理编码异常: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "查询服务异常，请稍后重试");
        }

        return result;
    }
}
