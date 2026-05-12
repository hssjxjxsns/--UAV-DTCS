package com.csu.cityuavdtcs.service;

import java.util.Map;

/**
 * 位置搜索服务接口
 * 用于处理地址搜索、地理编码、POI搜索等功能
 */
public interface LocationSearchService {

    /**
     * 根据关键词搜索位置（地理编码）
     * 将地址/地名转换为坐标信息
     *
     * @param keyword 搜索关键词（地址、地名、地标等）
     * @return 搜索结果列表，包含坐标、地址、级别等信息
     */
    Map<String, Object> searchLocation(String keyword);

    /**
     * POI搜索（兴趣点搜索）
     * 搜索特定类型的地点
     *
     * @param keyword 搜索关键词
     * @param city 城市限制（可选）
     * @return POI搜索结果
     */
    Map<String, Object> searchPOI(String keyword, String city);

    /**
     * 逆地理编码
     * 根据坐标获取地址信息
     *
     * @param lng 经度
     * @param lat 纬度
     * @return 地址信息
     */
    Map<String, Object> reverseGeocode(String lng, String lat);
}
