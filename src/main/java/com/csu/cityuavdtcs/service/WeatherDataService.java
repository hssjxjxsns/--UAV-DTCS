package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.WeatherData;
import java.util.List;

public interface WeatherDataService {
    WeatherData getLatestByStation(String stationName);
    List<WeatherData> getLatestAll();
    List<WeatherData> getTrendByStation(String stationName, String period);
    WeatherData addWeatherData(WeatherData data);
}
