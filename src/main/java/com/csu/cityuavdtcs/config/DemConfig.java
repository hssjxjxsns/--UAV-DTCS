package com.csu.cityuavdtcs.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * DEM 高程数据配置
 * RTMDEM 90米分辨率
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "dem")
public class DemConfig {
    /**
     * DEM 文件路径
     */
    private String filePath = "d:\\schja\\zuoye1\\srtm_59_08.img\\srtm_59_08.img";

    /**
     * RTMDEM 90米分辨率数据宽度（点数）
     * 90米分辨率，1度约111km，111km/90m ≈ 1233
     * 标准 SRTM 90m: 1201x1201
     */
    private int width = 1201;

    /**
     * RTMDEM 90米分辨率数据高度（点数）
     */
    private int height = 1201;

    /**
     * 起始经度（左下角）
     * 根据无人机坐标范围设置：
     * 最小经度: 113.923
     * 最大经度: 114.0679
     */
    private double startLon = 113.75;

    /**
     * 起始纬度（左下角）
     * 根据无人机坐标范围设置：
     * 最小纬度: 22.495
     * 最大纬度: 22.78
     */
    private double startLat = 22.42;

    /**
     * 经度跨度（度）
     */
    private double lonSpan = 0.5;

    /**
     * 纬度跨度（度）
     */
    private double latSpan = 0.5;

    /**
     * 缓存大小
     */
    private int cacheSize = 10000;
}
