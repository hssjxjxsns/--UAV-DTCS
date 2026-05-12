package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.WeatherData;
import com.csu.cityuavdtcs.mapper.WeatherDataMapper;
import com.csu.cityuavdtcs.service.WeatherDataService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WeatherDataServiceImpl implements WeatherDataService {

    private final WeatherDataMapper weatherDataMapper;

    public WeatherDataServiceImpl(WeatherDataMapper weatherDataMapper) {
        this.weatherDataMapper = weatherDataMapper;
    }

    @Override
    public WeatherData getLatestByStation(String stationName) {
        return weatherDataMapper.selectLatestByStation(stationName);
    }

    @Override
    public List<WeatherData> getLatestAll() {
        return weatherDataMapper.selectLatestAll();
    }

    @Override
    public List<WeatherData> getTrendByStation(String stationName, String period) {
        return weatherDataMapper.selectTrendByStation(stationName, period);
    }

    @Override
    public WeatherData addWeatherData(WeatherData data) {
        if (data.getRecordTime() == null) {
            data.setRecordTime(LocalDateTime.now());
        }
        weatherDataMapper.insert(data);
        return data;
    }
}
