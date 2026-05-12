package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.service.LocationSearchService;
import com.csu.cityuavdtcs.service.ProvinceResolverService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProvinceResolverServiceImpl implements ProvinceResolverService {
    private static final Logger logger = LoggerFactory.getLogger(ProvinceResolverServiceImpl.class);
    private final LocationSearchService locationSearchService;
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    public ProvinceResolverServiceImpl(LocationSearchService locationSearchService) {
        this.locationSearchService = locationSearchService;
    }

    @Override
    public String resolveProvince(Double lng, Double lat) {
        if (lng == null || lat == null) return null;
        String key = roundKey(lng, lat);
        String cached = cache.get(key);
        if (cached != null) return cached;

        Map<String, Object> res = locationSearchService.reverseGeocode(String.valueOf(lng), String.valueOf(lat));
        if (res == null) {
            logger.warn("逆地理编码返回null，坐标: lng={}, lat={}", lng, lat);
            return null;
        }
        Object success = res.get("success");
        if (!(success instanceof Boolean) || !((Boolean) success)) {
            Object message = res.get("message");
            logger.warn("逆地理编码失败: {}, 坐标: lng={}, lat={}", message, lng, lat);
            return null;
        }
        Object dataObj = res.get("data");
        if (!(dataObj instanceof Map)) {
            logger.warn("逆地理编码返回数据格式错误，坐标: lng={}, lat={}", lng, lat);
            return null;
        }
        Object provinceObj = ((Map<?, ?>) dataObj).get("province");
        if (provinceObj == null) {
            logger.warn("逆地理编码未返回省份信息，坐标: lng={}, lat={}", lng, lat);
            return null;
        }
        String province = String.valueOf(provinceObj).trim();
        if (province.isEmpty()) {
            logger.warn("逆地理编码返回的省份为空，坐标: lng={}, lat={}", lng, lat);
            return null;
        }
        logger.info("成功解析省份: {}, 坐标: lng={}, lat={}", province, lng, lat);
        cache.put(key, province);
        return province;
    }

    @Override
    public String resolveProvince(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) return null;
        return resolveProvince(lng.doubleValue(), lat.doubleValue());
    }

    @Override
    public String normalizeProvince(String province) {
        if (province == null) return null;
        String value = province.trim();
        if (value.isEmpty()) return null;
        if (value.endsWith("特别行政区")) {
            value = value.replace("特别行政区", "");
        }
        if (value.endsWith("自治区")) {
            value = value.replace("自治区", "");
        }
        if (value.endsWith("壮族")) {
            value = value.replace("壮族", "");
        }
        if (value.endsWith("回族")) {
            value = value.replace("回族", "");
        }
        if (value.endsWith("维吾尔")) {
            value = value.replace("维吾尔", "");
        }
        if (value.endsWith("省")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.endsWith("市")) {
            value = value.substring(0, value.length() - 1);
        }
        value = value.trim();
        return value.isEmpty() ? null : value;
    }

    private String roundKey(Double lng, Double lat) {
        double rlng = Math.round(lng * 100.0) / 100.0;
        double rlat = Math.round(lat * 100.0) / 100.0;
        return rlng + "," + rlat;
    }
}
