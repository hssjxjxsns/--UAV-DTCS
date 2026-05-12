package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.WeatherData;
import com.csu.cityuavdtcs.service.WeatherDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/weather")
public class WeatherDataController {

    @Autowired
    private WeatherDataService weatherDataService;

    @GetMapping("/latest")
    public Result<List<WeatherData>> getLatestAll() {
        List<WeatherData> data = weatherDataService.getLatestAll();
        return Result.success(data);
    }

    @GetMapping("/station/{stationName}")
    public Result<WeatherData> getLatestByStation(@PathVariable String stationName) {
        WeatherData data = weatherDataService.getLatestByStation(stationName);
        return Result.success(data);
    }

    @GetMapping("/trend")
    public Result<List<WeatherData>> getTrend(@RequestParam String stationName,
                                               @RequestParam(defaultValue = "day") String period) {
        List<WeatherData> data = weatherDataService.getTrendByStation(stationName, period);
        return Result.success(data);
    }

    @PostMapping
    public Result<WeatherData> addWeatherData(@RequestBody WeatherData data) {
        WeatherData saved = weatherDataService.addWeatherData(data);
        return Result.success(saved);
    }
}
