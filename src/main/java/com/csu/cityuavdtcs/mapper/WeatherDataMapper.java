package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.WeatherData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WeatherDataMapper {
    int insert(WeatherData data);
    int updateById(WeatherData data);
    WeatherData selectById(Long id);
    WeatherData selectLatestByStation(String stationName);
    List<WeatherData> selectLatestAll();
    List<WeatherData> selectTrendByStation(String stationName, String period);
    List<WeatherData> selectRecent(@Param("limit") int limit);  // 用于向量库初始化
}
