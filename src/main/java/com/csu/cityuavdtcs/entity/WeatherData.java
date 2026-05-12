package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WeatherData {
    private Long id;
    private String stationName;       // 气象站名称
    private BigDecimal latitude;      // 纬度
    private BigDecimal longitude;     // 经度
    private BigDecimal temperature;   // 温度(°C)
    private BigDecimal humidity;      // 湿度(%)
    private BigDecimal windSpeed;     // 风速(m/s)
    private Integer windDirection;    // 风向(0-360度)
    private BigDecimal precipitation; // 降水量(mm)
    private BigDecimal visibility;    // 可见度(km)
    private BigDecimal pressure;      // 气压(hPa)
    private String weatherCondition;  // 天气状况: SUNNY/CLOUDY/OVERCAST/LIGHT_RAIN/RAIN/HEAVY_RAIN/THUNDERSTORM/SNOW/FOG
    private BigDecimal uvIndex;       // 紫外线指数
    private BigDecimal aqi;           // 空气质量指数
    private LocalDateTime recordTime; // 记录时间
    private LocalDateTime createTime; // 创建时间
}
